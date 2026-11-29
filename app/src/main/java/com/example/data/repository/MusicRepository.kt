package com.example.data.repository

import android.net.Uri
import com.example.data.device.LocalAudioScanner
import com.example.data.local.FavoriteTrackEntity
import com.example.data.local.MusicDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.RecentTrackEntity
import com.example.data.remote.ArchiveOrgApiService
import com.example.data.remote.AudiusApiService
import com.example.data.remote.WikimediaCommonsApiService
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.PlaylistSummary
import com.example.model.PlaylistWithTracks
import com.example.model.Track
import com.example.model.TrackSource
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class MusicRepository(
  private val audiusApi: AudiusApiService,
  private val archiveApi: ArchiveOrgApiService,
  private val wikimediaApi: WikimediaCommonsApiService,
  private val localScanner: LocalAudioScanner,
  private val musicDao: MusicDao,
) {
  private val hostMutex = Mutex()
  @Volatile private var cachedAudiusHost: String? = null

  private suspend fun resolveAudiusHost(): String {
    cachedAudiusHost?.let { return it }
    return hostMutex.withLock {
      cachedAudiusHost?.let { return@withLock it }
      val resolved =
        runCatching {
            audiusApi.getDiscoveryNodes().data.orEmpty().firstOrNull { it.startsWith("https://") }
          }
          .getOrNull() ?: "https://api.audius.co"
      cachedAudiusHost = resolved
      resolved
    }
  }

  suspend fun fetchTrendingOnlineTracks(genre: String? = null): Result<List<Track>> =
    withContext(Dispatchers.IO) {
      if (genre == "Banjara") {
        return@withContext fetchBanjaraTracks()
      }
      runCatching {
        val host = resolveAudiusHost()
        val normalizedGenre = genre?.takeIf { it != "All" }
        val response =
          try {
            audiusApi.getTrendingTracks(
              url = "$host/v1/tracks/trending",
              genre = normalizedGenre,
            )
          } catch (e: Exception) {
            // Reset cached host and retry once via primary api.audius.co router
            cachedAudiusHost = null
            audiusApi.getTrendingTracks(
              url = "https://api.audius.co/v1/tracks/trending",
              genre = normalizedGenre,
            )
          }
        val activeHost = cachedAudiusHost ?: "https://api.audius.co"
        val tracks = response.data.orEmpty().mapNotNull { it.toTrack(activeHost) }.distinctBy { it.id }
        if (tracks.isEmpty() && normalizedGenre == null) {
          fetchArchiveFeaturedTracks().getOrThrow()
        } else {
          tracks
        }
      }
    }

  suspend fun fetchArchiveFeaturedTracks(): Result<List<Track>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val query = "mediatype:audio AND collection:(opensource_audio) AND format:(VBR MP3)"
        val docs = archiveApi.searchOpenAudio(query = query, rows = 8).response?.docs.orEmpty()
        coroutineScope {
          docs
            .mapNotNull { doc ->
              val id = doc.identifier?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
              async {
                runCatching {
                    val meta = archiveApi.getItemMetadata(id)
                    val mp3File =
                      meta.files.orEmpty().firstOrNull { file ->
                        val name = file.name.orEmpty()
                        name.endsWith(".mp3", ignoreCase = true) &&
                          !name.contains("_64kb", ignoreCase = true)
                      }
                    val mp3Name = mp3File?.name?.takeIf { it.isNotBlank() }
                    if (mp3File != null && mp3Name != null) {
                      val encodedName =
                        URLEncoder.encode(mp3Name, "UTF-8").replace("+", "%20")
                      Track(
                        id = "archive_$id",
                        title = doc.resolvedTitle(),
                        artist = doc.resolvedArtist(),
                        album = doc.resolvedAlbum(),
                        durationMs = mp3File.durationMs(),
                        streamUri = "https://archive.org/download/$id/$encodedName",
                        artworkUri = "https://archive.org/services/img/$id",
                        genre = "Open Archive",
                        source = TrackSource.ONLINE_ARCHIVE,
                      )
                    } else {
                      null
                    }
                  }
                  .getOrNull()
              }
            }
            .awaitAll()
            .filterNotNull()
            .distinctBy { it.id }
        }
      }
    }

  suspend fun fetchBanjaraTracks(): Result<List<Track>> =
    withContext(Dispatchers.IO) {
      runCatching {
        coroutineScope {
          val anchoredTitles =
            "File:Lambani Folk Song 1.webm|" +
              "File:OpenSpeaks-lmn-Lambadi-Nenavath Mohan-Meghavath Sathish-Teej, Seethla & Gharegharer Festivals.webm|" +
              "File:OpenSpeaks-Lmn-Lambadi-Meghavath Sathish-Nenavath Mohan-Problems for not Having Aadhaar.webm"

          val anchoredDeferred = async {
            runCatching {
              wikimediaApi
                .getFilesByTitles(titles = anchoredTitles)
                .query
                ?.pages
                ?.values
                ?.mapNotNull { it.toTrack(defaultGenre = "Banjara / Lambani") }
                .orEmpty()
            }.getOrDefault(emptyList())
          }

          val commonsSearchDeferred = async {
            runCatching {
              wikimediaApi
                .searchMediaFiles(
                  query = "(Lambani OR Banjara OR Lambadi OR \"Gor Banjara\") filetype:audio|video",
                  limit = 20,
                )
                .query
                ?.pages
                ?.values
                ?.mapNotNull { it.toTrack(defaultGenre = "Banjara / Lambani") }
                .orEmpty()
            }.getOrDefault(emptyList())
          }

          val audiusBanjaraDeferred = async {
            runCatching {
              val host = resolveAudiusHost()
              audiusApi
                .searchTracks(url = "$host/v1/tracks/search", query = "Banjara", limit = 15)
                .data
                .orEmpty()
                .mapNotNull { it.toTrack(host) }
            }.getOrDefault(emptyList())
          }

          val archiveBanjaraDeferred = async {
            runCatching {
              val docs =
                archiveApi
                  .searchOpenAudio(
                    query = "mediatype:audio AND (banjara OR lambani OR lambadi) AND format:(VBR MP3)",
                    rows = 6,
                  )
                  .response
                  ?.docs
                  .orEmpty()
              docs
                .mapNotNull { doc ->
                  val id = doc.identifier?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                  async {
                    runCatching {
                        val meta = archiveApi.getItemMetadata(id)
                        val mp3File =
                          meta.files.orEmpty().firstOrNull {
                            it.name.orEmpty().endsWith(".mp3", ignoreCase = true)
                          }
                        val mp3Name = mp3File?.name?.takeIf { it.isNotBlank() }
                        if (mp3File != null && mp3Name != null) {
                          val encodedName =
                            URLEncoder.encode(mp3Name, "UTF-8").replace("+", "%20")
                          Track(
                            id = "archive_$id",
                            title = doc.resolvedTitle(),
                            artist = doc.resolvedArtist(),
                            album = doc.resolvedAlbum(),
                            durationMs = mp3File.durationMs(),
                            streamUri = "https://archive.org/download/$id/$encodedName",
                            artworkUri = "https://archive.org/services/img/$id",
                            genre = "Banjara / Open Archive",
                            source = TrackSource.ONLINE_ARCHIVE,
                          )
                        } else {
                          null
                        }
                      }
                      .getOrNull()
                  }
                }
                .awaitAll()
                .filterNotNull()
            }.getOrDefault(emptyList())
          }

          (anchoredDeferred.await() +
            commonsSearchDeferred.await() +
            audiusBanjaraDeferred.await() +
            archiveBanjaraDeferred.await())
            .distinctBy { it.streamUri }
            .distinctBy { it.id }
        }
      }
    }

  suspend fun searchAllSources(query: String, localTracks: List<Track>): SearchBundle =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      if (trimmed.isBlank()) {
        return@withContext SearchBundle(
          onlineTracks = emptyList(),
          localTracks = emptyList(),
          artists = emptyList(),
          albums = emptyList(),
          errorMessage = null,
        )
      }

      coroutineScope {
        val localDeferred = async {
          val q = trimmed.lowercase()
          localTracks.filter {
            it.title.lowercase().contains(q) ||
              it.artist.lowercase().contains(q) ||
              it.album.lowercase().contains(q)
          }
        }

        val audiusDeferred = async {
          runCatching {
            val host = resolveAudiusHost()
            audiusApi
              .searchTracks(url = "$host/v1/tracks/search", query = trimmed)
              .data
              .orEmpty()
              .mapNotNull { it.toTrack(host) }
          }
        }

        val archiveDeferred = async {
          runCatching {
            val safeQ = trimmed.replace("\"", "").replace("(", "").replace(")", "")
            val docs =
              archiveApi
                .searchOpenAudio(
                  query = "mediatype:audio AND ($safeQ) AND format:(VBR MP3)",
                  rows = 6,
                )
                .response
                ?.docs
                .orEmpty()
            docs
              .mapNotNull { doc ->
                val id = doc.identifier?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                async {
                  runCatching {
                      val meta = archiveApi.getItemMetadata(id)
                      val mp3File =
                        meta.files.orEmpty().firstOrNull {
                          it.name.orEmpty().endsWith(".mp3", ignoreCase = true)
                        }
                      val mp3Name = mp3File?.name?.takeIf { it.isNotBlank() }
                      if (mp3File != null && mp3Name != null) {
                        val encodedName =
                          URLEncoder.encode(mp3Name, "UTF-8").replace("+", "%20")
                        Track(
                          id = "archive_$id",
                          title = doc.resolvedTitle(),
                          artist = doc.resolvedArtist(),
                          album = doc.resolvedAlbum(),
                          durationMs = mp3File.durationMs(),
                          streamUri = "https://archive.org/download/$id/$encodedName",
                          artworkUri = "https://archive.org/services/img/$id",
                          genre = "Open Archive",
                          source = TrackSource.ONLINE_ARCHIVE,
                        )
                      } else {
                        null
                      }
                    }
                    .getOrNull()
                }
              }
              .awaitAll()
              .filterNotNull()
          }
        }

        val wikimediaDeferred = async {
          runCatching {
            wikimediaApi
              .searchMediaFiles(query = "$trimmed filetype:audio|video", limit = 12)
              .query
              ?.pages
              ?.values
              ?.mapNotNull { it.toTrack() }
              .orEmpty()
          }
        }

        val localMatches = localDeferred.await().distinctBy { it.id }
        val audiusResult = audiusDeferred.await()
        val archiveResult = archiveDeferred.await()
        val wikimediaResult = wikimediaDeferred.await()

        val onlineMatches =
          (audiusResult.getOrDefault(emptyList()) +
            wikimediaResult.getOrDefault(emptyList()) +
            archiveResult.getOrDefault(emptyList()))
            .distinctBy { it.streamUri }
            .distinctBy { it.id }

        val combined = onlineMatches + localMatches
        val artists = buildArtistSummaries(combined)
        val albums = buildAlbumSummaries(combined)

        val error =
          if (
            audiusResult.isFailure &&
              archiveResult.isFailure &&
              wikimediaResult.isFailure &&
              localMatches.isEmpty()
          ) {
            "Offline or network unavailable. Check your connection to search online music."
          } else {
            null
          }

        SearchBundle(
          onlineTracks = onlineMatches,
          localTracks = localMatches,
          artists = artists,
          albums = albums,
          errorMessage = error,
        )
      }
    }

  fun hasAudioPermission(): Boolean = localScanner.hasAudioPermission()

  fun requiredAudioPermission(): String = localScanner.requiredAudioPermission()

  suspend fun scanLocalTracks(): List<Track> = localScanner.scanDeviceAudio()

  suspend fun trackFromPickedUri(uri: Uri): Track? = localScanner.trackFromPickedUri(uri)

  // Reactive Room Flows
  val favoritesFlow: Flow<List<Track>> =
    musicDao.observeFavorites().map { list -> list.map { it.toTrack() } }

  val favoriteIdsFlow: Flow<Set<String>> =
    musicDao.observeFavoriteIds().map { it.toSet() }

  val recentTracksFlow: Flow<List<Track>> =
    musicDao.observeRecentTracks().map { list -> list.map { it.toTrack() } }

  val playlistsFlow: Flow<List<PlaylistSummary>> =
    combine(musicDao.observePlaylists(), musicDao.observeAllPlaylistTracks()) { playlists, allTracks ->
      val grouped = allTracks.groupBy { it.playlistId }
      playlists.map { pl ->
        val tracks = grouped[pl.id].orEmpty()
        PlaylistSummary(
          id = pl.id,
          name = pl.name,
          createdAt = pl.createdAt,
          trackCount = tracks.size,
          coverArtUri = tracks.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
        )
      }
    }

  fun observePlaylistWithTracks(playlistId: Long): Flow<PlaylistWithTracks?> =
    combine(
      musicDao.observePlaylist(playlistId),
      musicDao.observeTracksForPlaylist(playlistId),
    ) { playlist, tracks ->
      playlist?.let {
        PlaylistWithTracks(
          id = it.id,
          name = it.name,
          createdAt = it.createdAt,
          tracks = tracks.map { entity -> entity.toTrack() },
        )
      }
    }

  suspend fun toggleFavorite(track: Track): Boolean {
    val currentlyFav = musicDao.isFavorite(track.id)
    if (currentlyFav) {
      musicDao.deleteFavorite(track.id)
    } else {
      musicDao.insertFavorite(FavoriteTrackEntity.fromTrack(track))
    }
    return !currentlyFav
  }

  suspend fun createPlaylist(name: String): Long {
    val clean = name.trim()
    require(clean.isNotEmpty()) { "Playlist name cannot be empty" }
    return musicDao.insertPlaylist(PlaylistEntity(name = clean))
  }

  suspend fun renamePlaylist(playlistId: Long, newName: String) {
    val clean = newName.trim()
    if (clean.isNotEmpty()) {
      musicDao.renamePlaylist(playlistId, clean)
    }
  }

  suspend fun deletePlaylist(playlistId: Long) {
    musicDao.deletePlaylist(playlistId)
  }

  suspend fun addTrackToPlaylist(playlistId: Long, track: Track) {
    musicDao.insertTrackIntoPlaylist(PlaylistTrackEntity.fromTrack(playlistId, track))
  }

  suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
    musicDao.removeTrackFromPlaylist(playlistId, trackId)
  }

  suspend fun recordPlayback(track: Track) {
    musicDao.upsertRecentTrack(RecentTrackEntity.fromTrack(track))
  }

  companion object {
    fun buildArtistSummaries(tracks: List<Track>): List<ArtistSummary> =
      tracks
        .groupBy { it.artist.trim() }
        .entries
        .sortedByDescending { it.value.size }
        .map { (artist, items) ->
          ArtistSummary(
            name = artist,
            trackCount = items.size,
            artworkUri = items.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
            tracks = items,
          )
        }

    fun buildAlbumSummaries(tracks: List<Track>): List<AlbumSummary> =
      tracks
        .groupBy { "${it.album.trim()}::${it.artist.trim()}" }
        .entries
        .sortedByDescending { it.value.size }
        .map { (_, items) ->
          val first = items.first()
          AlbumSummary(
            name = first.album.trim(),
            artist = first.artist.trim(),
            trackCount = items.size,
            artworkUri = items.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
            tracks = items,
          )
        }
  }
}

data class SearchBundle(
  val onlineTracks: List<Track>,
  val localTracks: List<Track>,
  val artists: List<ArtistSummary>,
  val albums: List<AlbumSummary>,
  val errorMessage: String?,
)
