package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.DiscoverUiState
import com.example.R
import com.example.model.Track
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SourceBadge
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.BrightLavender
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RadiantOrchid
import com.example.ui.theme.SoftViolet

private val DiscoverGenres =
  listOf("All", "Banjara", "Electronic", "Hip-Hop/Rap", "Pop", "Rock", "Ambient", "R&B/Soul")

@Composable
fun DiscoverScreen(
  state: DiscoverUiState,
  recentTracks: List<Track>,
  currentTrackId: String?,
  isPlaying: Boolean,
  favoriteIds: Set<String>,
  onSelectGenre: (String) -> Unit,
  onRefresh: () -> Unit,
  onPlayTracks: (List<Track>, Int) -> Unit,
  onToggleFavorite: (Track) -> Unit,
  onAddToPlaylist: (Track) -> Unit,
  onPlayNext: (Track) -> Unit,
  onAddToQueue: (Track) -> Unit,
  bottomContentPadding: androidx.compose.ui.unit.Dp,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("discover_screen"),
    contentPadding = PaddingValues(top = 12.dp, bottom = bottomContentPadding + 16.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    // Top Brand Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier.size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(NeonViolet, RadiantOrchid))),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.GraphicEq,
              contentDescription = null,
              tint = Color.White,
            )
          }
          Column {
            Text(
              text = "BHAGESH MUSIC",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Legal Indie Streaming & Offline Studio",
              style = MaterialTheme.typography.labelSmall,
              color = SoftViolet,
            )
          }
        }
        IconButton(
          onClick = onRefresh,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("discover_refresh_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = "Refresh online music",
            tint = BrightLavender,
          )
        }
      }
    }

    // Hero Banner Card
    item {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(196.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = state.trendingTracks.isNotEmpty()) {
              onPlayTracks(state.trendingTracks, 0)
            }
            .testTag("discover_hero_card")
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_discover_hero),
          contentDescription = "BHAGESH MUSIC neon soundwave studio banner",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  listOf(
                    ObsidianVoid.copy(alpha = 0.25f),
                    ObsidianVoid.copy(alpha = 0.72f),
                    ObsidianVoid.copy(alpha = 0.94f),
                  )
                )
              )
        )
        Column(
          modifier = Modifier.align(Alignment.BottomStart).padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "OPEN AUDIO • LIVE STREAM",
            style = MaterialTheme.typography.labelSmall,
            color = RadiantOrchid,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Pure Sound. Zero Limits.",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Button(
              onClick = {
                val list = state.trendingTracks.ifEmpty { state.archiveTracks }
                if (list.isNotEmpty()) onPlayTracks(list, 0) else onRefresh()
              },
              colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("play_trending_cta"),
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null)
              Spacer(modifier = Modifier.width(4.dp))
              Text(if (state.trendingTracks.isNotEmpty()) "Play Trending Mix" else "Load Streams")
            }
            if (state.trendingTracks.isNotEmpty()) {
              Text(
                text = "${state.trendingTracks.size} tracks ready",
                style = MaterialTheme.typography.labelMedium,
                color = BrightLavender,
              )
            }
          }
        }
      }
    }

    // Genre Filter Chips
    item {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(DiscoverGenres) { genre ->
          val selected = state.selectedGenre == genre
          FilterChip(
            selected = selected,
            onClick = { onSelectGenre(genre) },
            label = { Text(genre) },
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
            modifier = Modifier.testTag("genre_chip_$genre"),
          )
        }
      }
    }

    // Loading or Error State
    if (state.isLoading) {
      item {
        Box(
          modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(color = NeonViolet)
            Text(
              text = "Connecting to open streaming nodes...",
              style = MaterialTheme.typography.bodyMedium,
              color = MutedPlum,
            )
          }
        }
      }
    } else if (state.errorMessage != null && state.trendingTracks.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Rounded.WifiOff,
          title = "Online Stream Unavailable",
          subtitle = state.errorMessage,
          actionLabel = "Retry Stream",
          onAction = onRefresh,
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    }

    // Recently Played Horizontal Shelf
    if (recentTracks.isNotEmpty()) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SectionHeader(
            title = "Jump Back In",
            subtitle = "Recently played on BHAGESH MUSIC",
            modifier = Modifier.padding(horizontal = 16.dp),
          )
          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            itemsIndexed(recentTracks, key = { _, t -> "recent_${t.id}" }) { idx, track ->
              FeaturedSquareCard(
                track = track,
                isCurrent = track.id == currentTrackId,
                onClick = { onPlayTracks(recentTracks, idx) },
              )
            }
          }
        }
      }
    }

    // Banjara & Lambani Language Songs Section
    if (state.banjaraTracks.isNotEmpty() && state.selectedGenre != "Banjara") {
      item {
        SectionHeader(
          title = "Banjara & Lambani Songs",
          subtitle = "Open-license Banjara / Lambadi folk & community recordings",
          trailingLabel = "Play All",
          onTrailingClick = { onPlayTracks(state.banjaraTracks, 0) },
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }

      itemsIndexed(state.banjaraTracks, key = { _, t -> "banjara_${t.id}" }) { index, track ->
        TrackRowItem(
          track = track,
          isCurrentTrack = track.id == currentTrackId,
          isPlaying = isPlaying,
          isFavorite = favoriteIds.contains(track.id),
          onClick = { onPlayTracks(state.banjaraTracks, index) },
          onToggleFavorite = { onToggleFavorite(track) },
          onAddToPlaylist = { onAddToPlaylist(track) },
          onPlayNext = { onPlayNext(track) },
          onAddToQueue = { onAddToQueue(track) },
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    }

    // Trending Featured Carousel + Full List
    if (state.trendingTracks.isNotEmpty()) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SectionHeader(
            title = if (state.selectedGenre == "Banjara") "Banjara & Lambani Songs" else "Trending Now",
            subtitle =
              if (state.selectedGenre == "Banjara") {
                "Traditional Banjara, Lambani & Gor recordings"
              } else {
                "Independent & Creative Commons artists on Audius"
              },
            trailingLabel = "Play All",
            onTrailingClick = { onPlayTracks(state.trendingTracks, 0) },
            modifier = Modifier.padding(horizontal = 16.dp),
          )
          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            itemsIndexed(state.trendingTracks.take(8), key = { _, t -> "feat_${t.id}" }) { idx, track ->
              FeaturedSquareCard(
                track = track,
                isCurrent = track.id == currentTrackId,
                onClick = { onPlayTracks(state.trendingTracks, idx) },
              )
            }
          }
        }
      }

      item {
        SectionHeader(
          title = "Up Next in ${state.selectedGenre}",
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }

      itemsIndexed(state.trendingTracks, key = { _, t -> "trend_${t.id}" }) { index, track ->
        TrackRowItem(
          track = track,
          isCurrentTrack = track.id == currentTrackId,
          isPlaying = isPlaying,
          isFavorite = favoriteIds.contains(track.id),
          onClick = { onPlayTracks(state.trendingTracks, index) },
          onToggleFavorite = { onToggleFavorite(track) },
          onAddToPlaylist = { onAddToPlaylist(track) },
          onPlayNext = { onPlayNext(track) },
          onAddToQueue = { onAddToQueue(track) },
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    }

    // Internet Archive Open Audio Section
    if (state.archiveTracks.isNotEmpty()) {
      item {
        SectionHeader(
          title = "Open Audio Archive",
          subtitle = "Public domain & CC recordings from Internet Archive",
          trailingLabel = "Play All",
          onTrailingClick = { onPlayTracks(state.archiveTracks, 0) },
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }

      itemsIndexed(state.archiveTracks, key = { _, t -> "arch_${t.id}" }) { index, track ->
        TrackRowItem(
          track = track,
          isCurrentTrack = track.id == currentTrackId,
          isPlaying = isPlaying,
          isFavorite = favoriteIds.contains(track.id),
          onClick = { onPlayTracks(state.archiveTracks, index) },
          onToggleFavorite = { onToggleFavorite(track) },
          onAddToPlaylist = { onAddToPlaylist(track) },
          onPlayNext = { onPlayNext(track) },
          onAddToQueue = { onAddToQueue(track) },
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    }
  }
}

@Composable
private fun FeaturedSquareCard(
  track: Track,
  isCurrent: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    modifier =
      Modifier.width(152.dp)
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick),
    color = MidnightCard.copy(alpha = 0.85f),
    border =
      BorderStroke(
        width = if (isCurrent) 1.2.dp else 0.7.dp,
        color = if (isCurrent) NeonViolet else GlassBorder.copy(alpha = 0.45f),
      ),
    shape = RoundedCornerShape(18.dp),
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Box {
        TrackArtwork(
          artworkUri = track.artworkUri,
          contentDescription = track.title,
          modifier = Modifier.fillMaxWidth().height(132.dp),
          cornerRadius = 14.dp,
          isPlayingHighlight = isCurrent,
        )
        Box(
          modifier =
            Modifier.align(Alignment.BottomEnd)
              .padding(6.dp)
              .size(34.dp)
              .clip(CircleShape)
              .background(Brush.linearGradient(listOf(NeonViolet, RadiantOrchid))),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = "Play ${track.title}",
            tint = Color.White,
            modifier = Modifier.size(20.dp),
          )
        }
      }
      Text(
        text = track.title,
        style = MaterialTheme.typography.titleSmall,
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
        )
      }
    }
  }
}
