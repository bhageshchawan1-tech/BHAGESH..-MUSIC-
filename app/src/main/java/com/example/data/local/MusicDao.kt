package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
  // Favorites
  @Query("SELECT * FROM favorite_tracks ORDER BY addedAt DESC")
  fun observeFavorites(): Flow<List<FavoriteTrackEntity>>

  @Query("SELECT trackId FROM favorite_tracks")
  fun observeFavoriteIds(): Flow<List<String>>

  @Query("SELECT EXISTS(SELECT 1 FROM favorite_tracks WHERE trackId = :trackId)")
  suspend fun isFavorite(trackId: String): Boolean

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFavorite(entity: FavoriteTrackEntity)

  @Query("DELETE FROM favorite_tracks WHERE trackId = :trackId")
  suspend fun deleteFavorite(trackId: String)

  // Playlists
  @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
  fun observePlaylists(): Flow<List<PlaylistEntity>>

  @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
  fun observePlaylist(playlistId: Long): Flow<PlaylistEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPlaylist(playlist: PlaylistEntity): Long

  @Query("UPDATE playlists SET name = :newName WHERE id = :playlistId")
  suspend fun renamePlaylist(playlistId: Long, newName: String)

  @Query("DELETE FROM playlists WHERE id = :playlistId")
  suspend fun deletePlaylist(playlistId: Long)

  // Playlist Tracks
  @Query("SELECT * FROM playlist_tracks ORDER BY addedAt ASC")
  fun observeAllPlaylistTracks(): Flow<List<PlaylistTrackEntity>>

  @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY addedAt ASC")
  fun observeTracksForPlaylist(playlistId: Long): Flow<List<PlaylistTrackEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTrackIntoPlaylist(entity: PlaylistTrackEntity)

  @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
  suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String)

  // Recently Played
  @Query("SELECT * FROM recent_tracks ORDER BY playedAt DESC LIMIT 20")
  fun observeRecentTracks(): Flow<List<RecentTrackEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecentTrack(entity: RecentTrackEntity)
}
