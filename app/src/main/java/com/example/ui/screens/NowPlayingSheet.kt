package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.unit.dp
import com.example.model.PlayerUiState
import com.example.model.RepeatModeOption
import com.example.model.Track
import com.example.ui.components.EqualizerBars
import com.example.ui.components.SourceBadge
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatDuration
import com.example.ui.theme.BrightLavender
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RadiantOrchid
import com.example.ui.theme.SoftViolet
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingSheet(
  state: PlayerUiState,
  isFavorite: Boolean,
  onClose: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onSkipNext: () -> Unit,
  onSkipPrevious: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onToggleFavorite: (Track) -> Unit,
  onAddToPlaylist: (Track) -> Unit,
  onVolumeChange: (Float) -> Unit,
  onToggleMute: () -> Unit,
  onPlayQueueIndex: (Int) -> Unit,
  onRemoveQueueIndex: (Int) -> Unit,
) {
  BackHandler(onBack = onClose)

  val track = state.currentTrack ?: return
  var showQueueSheet by remember { mutableStateOf(false) }

  var isScrubbing by remember { mutableStateOf(false) }
  var scrubProgress by remember { mutableFloatStateOf(0f) }
  val durationMs = state.durationMs.coerceAtLeast(1L)
  val currentProgress =
    if (isScrubbing) scrubProgress
    else (state.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

  Surface(
    modifier = Modifier.fillMaxSize().testTag("now_playing_screen"),
    color = ObsidianVoid,
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(
                ElectricPurple.copy(alpha = 0.28f),
                DeepSpaceSurface,
                ObsidianVoid,
              )
            )
          )
          .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
      BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
      ) {
        val artworkMaxSize = (maxWidth - 48.dp).coerceIn(220.dp, 340.dp)

        Column(
          modifier =
            Modifier.widthIn(max = 560.dp)
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 24.dp, vertical = 10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // Top Header
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            IconButton(
              onClick = onClose,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("now_playing_collapse"),
            ) {
              Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Collapse player",
                tint = BrightLavender,
                modifier = Modifier.size(30.dp),
              )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "NOW PLAYING",
                style = MaterialTheme.typography.labelSmall,
                color = SoftViolet,
              )
              Text(
                text = track.album,
                style = MaterialTheme.typography.labelMedium,
                color = MutedPlum,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(
              onClick = { showQueueSheet = true },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("open_queue_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = "Up next queue",
                tint = BrightLavender,
              )
            }
          }

          Spacer(modifier = Modifier.height(18.dp))

          // Glowing Artwork Container
          Box(
            modifier =
              Modifier.size(artworkMaxSize)
                .clip(RoundedCornerShape(28.dp))
                .background(
                  Brush.radialGradient(
                    listOf(NeonViolet.copy(alpha = 0.35f), Color.Transparent)
                  )
                ),
            contentAlignment = Alignment.Center,
          ) {
            TrackArtwork(
              artworkUri = track.artworkUri,
              contentDescription = "${track.title} album cover",
              modifier = Modifier.fillMaxSize(),
              cornerRadius = 28.dp,
              isPlayingHighlight = true,
            )
          }

          Spacer(modifier = Modifier.height(22.dp))

          // Track Info + Favorite + Playlist Action
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                SourceBadge(source = track.source)
                if (!track.genre.isNullOrBlank()) {
                  Text(
                    text = track.genre,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedPlum,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              Text(
                text = track.title,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyLarge,
                color = MutedPlum,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(
              onClick = { onToggleFavorite(track) },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("now_playing_favorite"),
            ) {
              Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                tint = if (isFavorite) RadiantOrchid else MutedPlum,
              )
            }
            IconButton(
              onClick = { onAddToPlaylist(track) },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("now_playing_add_playlist"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                contentDescription = "Add to playlist",
                tint = BrightLavender,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Seek Progress Slider
          Slider(
            value = currentProgress,
            onValueChange = { value ->
              isScrubbing = true
              scrubProgress = value
            },
            onValueChangeFinished = {
              val targetMs = (scrubProgress * durationMs).toLong()
              onSeekTo(targetMs)
              isScrubbing = false
            },
            colors =
              SliderDefaults.colors(
                thumbColor = RadiantOrchid,
                activeTrackColor = NeonViolet,
                inactiveTrackColor = GlassBorder.copy(alpha = 0.55f),
              ),
            modifier = Modifier.fillMaxWidth().testTag("now_playing_seek_slider"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            val shownPos =
              if (isScrubbing) (scrubProgress * durationMs).toLong() else state.positionMs
            Text(
              text = formatDuration(shownPos),
              style = MaterialTheme.typography.labelMedium,
              color = SoftViolet,
            )
            Text(
              text = formatDuration(state.durationMs),
              style = MaterialTheme.typography.labelMedium,
              color = MutedPlum,
            )
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Transport Controls
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            IconButton(
              onClick = onToggleShuffle,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("shuffle_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = "Shuffle",
                tint = if (state.shuffleEnabled) RadiantOrchid else MutedPlum,
              )
            }
            IconButton(
              onClick = onSkipPrevious,
              modifier = Modifier.minimumInteractiveComponentSize().size(52.dp).testTag("prev_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous track",
                tint = Color.White,
                modifier = Modifier.size(34.dp),
              )
            }
            Box(
              modifier =
                Modifier.size(72.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(NeonViolet, RadiantOrchid)))
                  .clickable(onClick = onTogglePlayPause)
                  .testTag("play_pause_button"),
              contentAlignment = Alignment.Center,
            ) {
              if (state.isBuffering) {
                CircularProgressIndicator(
                  color = Color.White,
                  strokeWidth = 3.dp,
                  modifier = Modifier.size(30.dp),
                )
              } else {
                Icon(
                  imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                  contentDescription = if (state.isPlaying) "Pause" else "Play",
                  tint = Color.White,
                  modifier = Modifier.size(38.dp),
                )
              }
            }
            IconButton(
              onClick = onSkipNext,
              modifier = Modifier.minimumInteractiveComponentSize().size(52.dp).testTag("next_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Next track",
                tint = Color.White,
                modifier = Modifier.size(34.dp),
              )
            }
            IconButton(
              onClick = onCycleRepeat,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("repeat_button"),
            ) {
              val icon =
                if (state.repeatMode == RepeatModeOption.ONE) Icons.Rounded.RepeatOne
                else Icons.Rounded.Repeat
              val tint =
                if (state.repeatMode == RepeatModeOption.OFF) MutedPlum else RadiantOrchid
              Icon(imageVector = icon, contentDescription = "Repeat mode", tint = tint)
            }
          }

          Spacer(modifier = Modifier.height(20.dp))

          // Real Device Media Volume Card
          Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MidnightCard.copy(alpha = 0.85f),
            border = BorderStroke(0.75.dp, GlassBorder.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(18.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = onToggleMute,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("mute_button"),
              ) {
                val volIcon =
                  when {
                    state.isMuted || state.volumeFraction <= 0.01f -> Icons.AutoMirrored.Rounded.VolumeOff
                    state.volumeFraction < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
                    else -> Icons.AutoMirrored.Rounded.VolumeUp
                  }
                Icon(
                  imageVector = volIcon,
                  contentDescription = if (state.isMuted) "Unmute" else "Mute",
                  tint = SoftViolet,
                )
              }
              Slider(
                value = state.volumeFraction,
                onValueChange = onVolumeChange,
                colors =
                  SliderDefaults.colors(
                    thumbColor = SoftViolet,
                    activeTrackColor = NeonViolet,
                    inactiveTrackColor = GlassBorder.copy(alpha = 0.45f),
                  ),
                modifier = Modifier.weight(1f).testTag("volume_slider"),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "${(state.volumeFraction * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = BrightLavender,
              )
            }
          }

          Spacer(modifier = Modifier.height(18.dp))
        }
      }
    }
  }

  if (showQueueSheet) {
    ModalBottomSheet(
      onDismissRequest = { showQueueSheet = false },
      containerColor = MidnightCard,
      contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text(
          text = "Up Next (${state.queue.size})",
          style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          contentPadding = PaddingValues(bottom = 28.dp),
        ) {
          itemsIndexed(state.queue) { index, item ->
            val isCurrent = index == state.currentIndex
            Surface(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onPlayQueueIndex(index) },
              color = if (isCurrent) ElevatedCard else MidnightCard,
              border =
                BorderStroke(
                  width = if (isCurrent) 1.dp else 0.5.dp,
                  color = if (isCurrent) NeonViolet else GlassBorder.copy(alpha = 0.4f),
                ),
              shape = RoundedCornerShape(14.dp),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TrackArtwork(
                  artworkUri = item.artworkUri,
                  contentDescription = item.title,
                  modifier = Modifier.size(44.dp),
                  cornerRadius = 10.dp,
                  isPlayingHighlight = isCurrent,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isCurrent) BrightLavender else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = item.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedPlum,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (isCurrent) {
                  EqualizerBars(isAnimating = state.isPlaying)
                  Spacer(modifier = Modifier.width(6.dp))
                } else {
                  IconButton(
                    onClick = { onRemoveQueueIndex(index) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      Icons.Rounded.Close,
                      contentDescription = "Remove from queue",
                      tint = MutedPlum,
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
