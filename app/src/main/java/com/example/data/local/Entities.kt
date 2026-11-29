package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.Track
import com.example.model.TrackSource

@Entity(tableName = "favorite_tracks")
data class FavoriteTrackEntity(
  @PrimaryKey val trackId: String,
  val title: String,
  val artist: String,
  val album: String,
  val durationMs: Long,
  val streamUri: String,
  val artworkUri: String?,
  val genre: String?,
  val source: String,
  val addedAt: Long = System.currentTimeMillis(),
) {
  fun toTrack(): Track =
    Track(
      id = trackId,
      title = title,
      artist = artist,
      album = album,
      durationMs = durationMs,
      streamUri = streamUri,
      artworkUri = artworkUri,
      genre = genre,
      source = runCatching { TrackSource.valueOf(source) }.getOrDefault(TrackSource.ONLINE_AUDIUS),
    )

  companion object {
    fun fromTrack(track: Track): FavoriteTrackEntity =
      FavoriteTrackEntity(
        trackId = track.id,
        title = track.title,
        artist = track.artist,
        album = track.album,
        durationMs = track.durationMs,
        streamUri = track.streamUri,
        artworkUri = track.artworkUri,
        genre = track.genre,
        source = track.source.name,
      )
  }
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "playlist_tracks",
  primaryKeys = ["playlistId", "trackId"],
  foreignKeys =
    [
      ForeignKey(
        entity = PlaylistEntity::class,
        parentColumns = ["id"],
        childColumns = ["playlistId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("playlistId")],
)
data class PlaylistTrackEntity(
  val playlistId: Long,
  val trackId: String,
  val title: String,
  val artist: String,
  val album: String,
  val durationMs: Long,
  val streamUri: String,
  val artworkUri: String?,
  val genre: String?,
  val source: String,
  val addedAt: Long = System.currentTimeMillis(),
) {
  fun toTrack(): Track =
    Track(
      id = trackId,
      title = title,
      artist = artist,
      album = album,
      durationMs = durationMs,
      streamUri = streamUri,
      artworkUri = artworkUri,
      genre = genre,
      source = runCatching { TrackSource.valueOf(source) }.getOrDefault(TrackSource.ONLINE_AUDIUS),
    )

  companion object {
    fun fromTrack(playlistId: Long, track: Track): PlaylistTrackEntity =
      PlaylistTrackEntity(
        playlistId = playlistId,
        trackId = track.id,
        title = track.title,
        artist = track.artist,
        album = track.album,
        durationMs = track.durationMs,
        streamUri = track.streamUri,
        artworkUri = track.artworkUri,
        genre = track.genre,
        source = track.source.name,
      )
  }
}

@Entity(tableName = "recent_tracks")
data class RecentTrackEntity(
  @PrimaryKey val trackId: String,
  val title: String,
  val artist: String,
  val album: String,
  val durationMs: Long,
  val streamUri: String,
  val artworkUri: String?,
  val genre: String?,
  val source: String,
  val playedAt: Long = System.currentTimeMillis(),
) {
  fun toTrack(): Track =
    Track(
      id = trackId,
      title = title,
      artist = artist,
      album = album,
      durationMs = durationMs,
      streamUri = streamUri,
      artworkUri = artworkUri,
      genre = genre,
      source = runCatching { TrackSource.valueOf(source) }.getOrDefault(TrackSource.ONLINE_AUDIUS),
    )

  companion object {
    fun fromTrack(track: Track): RecentTrackEntity =
      RecentTrackEntity(
        trackId = track.id,
        title = track.title,
        artist = track.artist,
        album = track.album,
        durationMs = track.durationMs,
        streamUri = track.streamUri,
        artworkUri = track.artworkUri,
        genre = track.genre,
        source = track.source.name,
      )
  }
}
