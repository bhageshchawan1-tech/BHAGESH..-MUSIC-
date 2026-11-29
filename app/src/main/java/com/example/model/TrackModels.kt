package com.example.model

enum class TrackSource(val label: String) {
  ONLINE_AUDIUS("STREAM"),
  ONLINE_ARCHIVE("ARCHIVE"),
  ONLINE_COMMONS("CC OPEN"),
  LOCAL_DEVICE("OFFLINE"),
}

data class Track(
  val id: String,
  val title: String,
  val artist: String,
  val album: String,
  val durationMs: Long,
  val streamUri: String,
  val artworkUri: String? = null,
  val genre: String? = null,
  val source: TrackSource,
  val playCount: Long = 0L,
)

data class ArtistSummary(
  val name: String,
  val trackCount: Int,
  val artworkUri: String?,
  val tracks: List<Track>,
)

data class AlbumSummary(
  val name: String,
  val artist: String,
  val trackCount: Int,
  val artworkUri: String?,
  val tracks: List<Track>,
)

data class PlaylistSummary(
  val id: Long,
  val name: String,
  val createdAt: Long,
  val trackCount: Int,
  val coverArtUri: String?,
)

data class PlaylistWithTracks(
  val id: Long,
  val name: String,
  val createdAt: Long,
  val tracks: List<Track>,
)

enum class RepeatModeOption {
  OFF,
  ALL,
  ONE,
}

data class PlayerUiState(
  val currentTrack: Track? = null,
  val queue: List<Track> = emptyList(),
  val currentIndex: Int = -1,
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val shuffleEnabled: Boolean = false,
  val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
  val volumeFraction: Float = 0.75f,
  val isMuted: Boolean = false,
  val errorMessage: String? = null,
)
