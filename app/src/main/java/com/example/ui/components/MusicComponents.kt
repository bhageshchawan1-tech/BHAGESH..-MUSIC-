package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.PlaylistSummary
import com.example.model.Track
import com.example.model.TrackSource
import com.example.ui.theme.BrightLavender
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.RadiantOrchid
import com.example.ui.theme.SoftViolet
import java.util.Locale

fun formatDuration(ms: Long): String {
  if (ms <= 0L) return "0:00"
  val totalSeconds = ms / 1000L
  val minutes = totalSeconds / 60L
  val seconds = totalSeconds % 60L
  val hours = minutes / 60L
  return if (hours > 0L) {
    String.format(Locale.US, "%d:%02d:%02d", hours, minutes % 60L, seconds)
  } else {
    String.format(Locale.US, "%d:%02d", minutes, seconds)
  }
}

@Composable
fun TrackArtwork(
  artworkUri: String?,
  contentDescription: String,
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 12.dp,
  isPlayingHighlight: Boolean = false,
) {
  val borderModifier =
    if (isPlayingHighlight) {
      Modifier.border(
        width = 1.5.dp,
        brush = Brush.linearGradient(listOf(NeonViolet, RadiantOrchid)),
        shape = RoundedCornerShape(cornerRadius),
      )
    } else {
      Modifier.border(
        width = 0.75.dp,
        color = GlassBorder.copy(alpha = 0.6f),
        shape = RoundedCornerShape(cornerRadius),
      )
    }

  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(cornerRadius))
        .background(MidnightCard)
        .then(borderModifier),
    contentAlignment = Alignment.Center,
  ) {
    if (artworkUri.isNullOrBlank()) {
      Image(
        painter = painterResource(id = R.drawable.img_default_artwork),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      AsyncImage(
        model = artworkUri,
        contentDescription = contentDescription,
        placeholder = painterResource(id = R.drawable.img_default_artwork),
        error = painterResource(id = R.drawable.img_default_artwork),
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
fun EqualizerBars(modifier: Modifier = Modifier, isAnimating: Boolean = true) {
  val transition = rememberInfiniteTransition(label = "eq")
  val bar1 by
    transition.animateFloat(
      initialValue = 0.3f,
      targetValue = 1.0f,
      animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
      label = "b1",
    )
  val bar2 by
    transition.animateFloat(
      initialValue = 0.9f,
      targetValue = 0.25f,
      animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
      label = "b2",
    )
  val bar3 by
    transition.animateFloat(
      initialValue = 0.4f,
      targetValue = 0.95f,
      animationSpec = infiniteRepeatable(tween(360), RepeatMode.Reverse),
      label = "b3",
    )

  val heights = if (isAnimating) listOf(bar1, bar2, bar3) else listOf(0.45f, 0.7f, 0.45f)
  Row(
    modifier = modifier.height(16.dp),
    horizontalArrangement = Arrangement.spacedBy(2.5.dp),
    verticalAlignment = Alignment.Bottom,
  ) {
    heights.forEach { frac ->
      Box(
        modifier =
          Modifier.width(3.dp)
            .height((16.dp * frac).coerceAtLeast(4.dp))
            .clip(RoundedCornerShape(2.dp))
            .background(Brush.verticalGradient(listOf(RadiantOrchid, NeonViolet)))
      )
    }
  }
}

@Composable
fun SourceBadge(source: TrackSource, modifier: Modifier = Modifier) {
  val (bgColor, textColor) =
    when (source) {
      TrackSource.ONLINE_AUDIUS -> NeonViolet.copy(alpha = 0.18f) to SoftViolet
      TrackSource.ONLINE_ARCHIVE -> RadiantOrchid.copy(alpha = 0.16f) to BrightLavender
      TrackSource.ONLINE_COMMONS -> Color(0xFF34D399).copy(alpha = 0.18f) to Color(0xFF34D399)
      TrackSource.LOCAL_DEVICE -> NeonCyan.copy(alpha = 0.16f) to NeonCyan
    }
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(6.dp))
        .background(bgColor)
        .padding(horizontal = 6.dp, vertical = 2.dp)
  ) {
    Text(
      text = source.label,
      style = MaterialTheme.typography.labelSmall,
      color = textColor,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
fun TrackRowItem(
  track: Track,
  isCurrentTrack: Boolean,
  isPlaying: Boolean,
  isFavorite: Boolean,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
  onAddToPlaylist: () -> Unit,
  onPlayNext: () -> Unit,
  onAddToQueue: () -> Unit,
  modifier: Modifier = Modifier,
  onRemoveFromPlaylist: (() -> Unit)? = null,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .testTag("track_row_${track.id}"),
    color = if (isCurrentTrack) ElevatedCard.copy(alpha = 0.92f) else MidnightCard.copy(alpha = 0.65f),
    border =
      BorderStroke(
        width = if (isCurrentTrack) 1.dp else 0.5.dp,
        color = if (isCurrentTrack) NeonViolet.copy(alpha = 0.7f) else GlassBorder.copy(alpha = 0.35f),
      ),
    shape = RoundedCornerShape(16.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(contentAlignment = Alignment.Center) {
        TrackArtwork(
          artworkUri = track.artworkUri,
          contentDescription = "${track.title} artwork",
          modifier = Modifier.size(52.dp),
          cornerRadius = 12.dp,
          isPlayingHighlight = isCurrentTrack,
        )
        if (isCurrentTrack) {
          Box(
            modifier =
              Modifier.size(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center,
          ) {
            EqualizerBars(isAnimating = isPlaying)
          }
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.titleSmall,
          color = if (isCurrentTrack) BrightLavender else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          SourceBadge(source = track.source)
          Text(
            text = track.artist,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedPlum,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (track.durationMs > 0L) {
            Text(
              text = "• ${formatDuration(track.durationMs)}",
              style = MaterialTheme.typography.labelSmall,
              color = MutedPlum.copy(alpha = 0.85f),
            )
          }
        }
      }

      IconButton(
        onClick = onToggleFavorite,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("fav_btn_${track.id}"),
      ) {
        Icon(
          imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
          contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
          tint = if (isFavorite) RadiantOrchid else MutedPlum,
        )
      }

      Box {
        IconButton(
          onClick = { menuExpanded = true },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("more_btn_${track.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = "Track options",
            tint = MutedPlum,
          )
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
          DropdownMenuItem(
            text = { Text("Play Next") },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onPlayNext()
            },
          )
          DropdownMenuItem(
            text = { Text("Add to Queue") },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onAddToQueue()
            },
          )
          DropdownMenuItem(
            text = { Text("Add to Playlist") },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onAddToPlaylist()
            },
          )
          if (onRemoveFromPlaylist != null) {
            DropdownMenuItem(
              text = { Text("Remove from Playlist") },
              leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onRemoveFromPlaylist()
              },
            )
          }
        }
      }
    }
  }
}

@Composable
fun MiniPlayerBar(
  track: Track,
  isPlaying: Boolean,
  isBuffering: Boolean,
  positionMs: Long,
  durationMs: Long,
  onOpenNowPlaying: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onSkipNext: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val progress =
    if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp)
        .clip(RoundedCornerShape(20.dp))
        .clickable(onClick = onOpenNowPlaying)
        .testTag("mini_player_bar"),
    color = ElevatedCard.copy(alpha = 0.96f),
    border =
      BorderStroke(
        width = 1.dp,
        brush = Brush.horizontalGradient(listOf(NeonViolet.copy(alpha = 0.7f), RadiantOrchid.copy(alpha = 0.55f))),
      ),
    shadowElevation = 12.dp,
    shape = RoundedCornerShape(20.dp),
  ) {
    Column {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TrackArtwork(
          artworkUri = track.artworkUri,
          contentDescription = "${track.title} album art",
          modifier = Modifier.size(46.dp),
          cornerRadius = 11.dp,
          isPlayingHighlight = isPlaying,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = if (isBuffering) "Buffering stream..." else track.artist,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isBuffering) SoftViolet else MutedPlum,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(
          onClick = onTogglePlayPause,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(Brush.linearGradient(listOf(NeonViolet, RadiantOrchid)))
              .size(42.dp)
              .testTag("mini_play_pause_button"),
        ) {
          Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = Color.White,
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        IconButton(
          onClick = onSkipNext,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("mini_next_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.SkipNext,
            contentDescription = "Next track",
            tint = BrightLavender,
          )
        }
      }
      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth().height(3.dp),
        color = RadiantOrchid,
        trackColor = GlassBorder.copy(alpha = 0.45f),
      )
    }
  }
}

@Composable
fun CreatePlaylistDialog(
  onDismiss: () -> Unit,
  onCreate: (String) -> Unit,
  initialName: String = "",
  title: String = "Create Playlist",
  confirmLabel: String = "Create",
) {
  var name by remember { mutableStateOf(initialName) }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MidnightCard,
    title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
    text = {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Playlist name") },
        placeholder = { Text("Late Night Synthwave") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("playlist_name_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = { if (name.isNotBlank()) onCreate(name.trim()) },
        enabled = name.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
        modifier = Modifier.testTag("confirm_create_playlist_button"),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = MutedPlum) }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
  track: Track,
  playlists: List<PlaylistSummary>,
  onDismiss: () -> Unit,
  onSelectPlaylist: (PlaylistSummary) -> Unit,
  onCreateNewPlaylist: (String) -> Unit,
) {
  var showCreateDialog by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MidnightCard,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
      Text(
        text = "Add to Playlist",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "${track.title} • ${track.artist}",
        style = MaterialTheme.typography.bodyMedium,
        color = MutedPlum,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(16.dp))

      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { showCreateDialog = true }
            .testTag("sheet_new_playlist_button"),
        color = NeonViolet.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(14.dp),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, tint = BrightLavender)
          Text(
            text = "New Playlist",
            style = MaterialTheme.typography.titleSmall,
            color = BrightLavender,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      if (playlists.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "No playlists yet. Tap \"New Playlist\" above.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedPlum,
          )
        }
      } else {
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          contentPadding = PaddingValues(bottom = 28.dp),
        ) {
          items(playlists, key = { it.id }) { pl ->
            Surface(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onSelectPlaylist(pl) }
                  .testTag("select_playlist_${pl.id}"),
              color = ElevatedCard.copy(alpha = 0.7f),
              shape = RoundedCornerShape(14.dp),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TrackArtwork(
                  artworkUri = pl.coverArtUri,
                  contentDescription = pl.name,
                  modifier = Modifier.size(44.dp),
                  cornerRadius = 10.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = pl.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${pl.trackCount} songs",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedPlum,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    CreatePlaylistDialog(
      onDismiss = { showCreateDialog = false },
      onCreate = { name ->
        showCreateDialog = false
        onCreateNewPlaylist(name)
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionTracksSheet(
  title: String,
  subtitle: String,
  artworkUri: String?,
  tracks: List<Track>,
  currentTrackId: String?,
  isPlaying: Boolean,
  favoriteIds: Set<String>,
  onDismiss: () -> Unit,
  onPlayAll: (Int) -> Unit,
  onToggleFavorite: (Track) -> Unit,
  onAddToPlaylist: (Track) -> Unit,
  onPlayNext: (Track) -> Unit,
  onAddToQueue: (Track) -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MidnightCard,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        TrackArtwork(
          artworkUri = artworkUri,
          contentDescription = title,
          modifier = Modifier.size(64.dp),
          cornerRadius = 14.dp,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "$subtitle • ${tracks.size} songs",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedPlum,
          )
        }
        Button(
          onClick = { onPlayAll(0) },
          colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("collection_play_all"),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null)
          Spacer(modifier = Modifier.width(4.dp))
          Text("Play")
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
      ) {
        itemsIndexed(tracks, key = { _, item -> item.id }) { index, track ->
          TrackRowItem(
            track = track,
            isCurrentTrack = track.id == currentTrackId,
            isPlaying = isPlaying,
            isFavorite = favoriteIds.contains(track.id),
            onClick = { onPlayAll(index) },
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

@Composable
fun EmptyStateCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.MusicNote,
  title: String,
  subtitle: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MidnightCard.copy(alpha = 0.75f),
    border = BorderStroke(0.75.dp, GlassBorder.copy(alpha = 0.5f)),
    shape = RoundedCornerShape(20.dp),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(56.dp)
            .clip(CircleShape)
            .background(NeonViolet.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = SoftViolet, modifier = Modifier.size(28.dp))
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MutedPlum,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Button(
          onClick = onAction,
          colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("empty_state_action"),
        ) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun SectionHeader(
  title: String,
  subtitle: String? = null,
  trailingLabel: String? = null,
  onTrailingClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MutedPlum,
        )
      }
    }
    if (trailingLabel != null && onTrailingClick != null) {
      TextButton(
        onClick = onTrailingClick,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(trailingLabel, color = SoftViolet)
      }
    }
  }
}

@Composable
fun ArtistOrAlbumCard(
  title: String,
  subtitle: String,
  artworkUri: String?,
  isAlbum: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
    color = MidnightCard.copy(alpha = 0.78f),
    border = BorderStroke(0.6.dp, GlassBorder.copy(alpha = 0.45f)),
    shape = RoundedCornerShape(16.dp),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(contentAlignment = Alignment.Center) {
        TrackArtwork(
          artworkUri = artworkUri,
          contentDescription = title,
          modifier = Modifier.size(54.dp),
          cornerRadius = if (isAlbum) 12.dp else 27.dp,
        )
        if (artworkUri.isNullOrBlank() && isAlbum) {
          Icon(
            Icons.Rounded.Album,
            contentDescription = null,
            tint = SoftViolet.copy(alpha = 0.85f),
            modifier = Modifier.size(24.dp),
          )
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MutedPlum,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
