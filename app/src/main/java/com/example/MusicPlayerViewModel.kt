package com.example

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.MusicRepository
import com.example.data.repository.SearchBundle
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.PlayerUiState
import com.example.model.PlaylistSummary
import com.example.model.PlaylistWithTracks
import com.example.model.Track
import com.example.playback.PlaybackController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiscoverUiState(
  val selectedGenre: String = "All",
  val trendingTracks: List<Track> = emptyList(),
  val banjaraTracks: List<Track> = emptyList(),
  val archiveTracks: List<Track> = emptyList(),
  val isLoading: Boolean = true,
  val errorMessage: String? = null,
)

data class SearchUiState(
  val query: String = "",
  val isSearching: Boolean = false,
  val bundle: SearchBundle =
    SearchBundle(
      onlineTracks = emptyList(),
      localTracks = emptyList(),
      artists = emptyList(),
      albums = emptyList(),
      errorMessage = null,
    ),
)

data class LibraryUiState(
  val hasAudioPermission: Boolean = false,
  val isScanningLocal: Boolean = false,
  val localTracks: List<Track> = emptyList(),
  val localArtists: List<ArtistSummary> = emptyList(),
  val localAlbums: List<AlbumSummary> = emptyList(),
)

class MusicPlayerViewModel(
  private val repository: MusicRepository,
  private val playbackController: PlaybackController,
) : ViewModel() {

  val playerState: StateFlow<PlayerUiState> = playbackController.state

  private val _discoverState = MutableStateFlow(DiscoverUiState())
  val discoverState: StateFlow<DiscoverUiState> = _discoverState.asStateFlow()

  private val _searchState = MutableStateFlow(SearchUiState())
  val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

  private val _libraryState =
    MutableStateFlow(LibraryUiState(hasAudioPermission = repository.hasAudioPermission()))
  val libraryState: StateFlow<LibraryUiState> = _libraryState.asStateFlow()

  val favorites: StateFlow<List<Track>> =
    repository.favoritesFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5_000),
      emptyList(),
    )

  val favoriteIds: StateFlow<Set<String>> =
    repository.favoriteIdsFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5_000),
      emptySet(),
    )

  val recentTracks: StateFlow<List<Track>> =
    repository.recentTracksFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5_000),
      emptyList(),
    )

  val playlists: StateFlow<List<PlaylistSummary>> =
    repository.playlistsFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5_000),
      emptyList(),
    )

  private val _isNowPlayingVisible = MutableStateFlow(false)
  val isNowPlayingVisible: StateFlow<Boolean> = _isNowPlayingVisible.asStateFlow()

  private val _trackForPlaylistSheet = MutableStateFlow<Track?>(null)
  val trackForPlaylistSheet: StateFlow<Track?> = _trackForPlaylistSheet.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  private var searchJob: Job? = null

  init {
    refreshDiscover()
    refreshLocalLibrary()
  }

  fun requiredAudioPermission(): String = repository.requiredAudioPermission()

  fun refreshDiscover(genre: String = _discoverState.value.selectedGenre) {
    _discoverState.update { it.copy(selectedGenre = genre, isLoading = true, errorMessage = null) }
    viewModelScope.launch {
      val trendingResult = repository.fetchTrendingOnlineTracks(genre)
      val banjaraResult =
        if (genre == "Banjara") {
          trendingResult
        } else if (_discoverState.value.banjaraTracks.isEmpty()) {
          repository.fetchBanjaraTracks()
        } else {
          Result.success(_discoverState.value.banjaraTracks)
        }
      val archiveResult =
        if (_discoverState.value.archiveTracks.isEmpty()) {
          repository.fetchArchiveFeaturedTracks()
        } else {
          Result.success(_discoverState.value.archiveTracks)
        }

      _discoverState.update { current ->
        val tracks = trendingResult.getOrDefault(emptyList())
        val banjara = banjaraResult.getOrDefault(current.banjaraTracks)
        val archive = archiveResult.getOrDefault(current.archiveTracks)
        val err =
          if (trendingResult.isFailure && tracks.isEmpty() && banjara.isEmpty() && archive.isEmpty()) {
            "Unable to load online music. Check your internet connection or play offline songs."
          } else {
            null
          }
        current.copy(
          trendingTracks = tracks,
          banjaraTracks = banjara,
          archiveTracks = archive,
          isLoading = false,
          errorMessage = err,
        )
      }
    }
  }

  fun refreshLocalLibrary() {
    val granted = repository.hasAudioPermission()
    _libraryState.update { it.copy(hasAudioPermission = granted, isScanningLocal = granted) }
    if (!granted) return

    viewModelScope.launch {
      val local = repository.scanLocalTracks()
      _libraryState.update {
        it.copy(
          hasAudioPermission = true,
          isScanningLocal = false,
          localTracks = local,
          localArtists = MusicRepository.buildArtistSummaries(local),
          localAlbums = MusicRepository.buildAlbumSummaries(local),
        )
      }
    }
  }

  fun onAudioPermissionResult(granted: Boolean) {
    _libraryState.update { it.copy(hasAudioPermission = granted) }
    if (granted) {
      refreshLocalLibrary()
    } else {
      showMessage("Audio permission denied. You can still pick individual files or stream online.")
    }
  }

  fun onPickedAudioFile(uri: Uri) {
    viewModelScope.launch {
      val track = repository.trackFromPickedUri(uri)
      if (track != null) {
        playbackController.playTracks(listOf(track), 0)
        _isNowPlayingVisible.value = true
      } else {
        showMessage("Could not read the selected audio file.")
      }
    }
  }

  fun onSearchQueryChanged(query: String) {
    _searchState.update { it.copy(query = query) }
    searchJob?.cancel()
    if (query.isBlank()) {
      _searchState.update {
        it.copy(
          isSearching = false,
          bundle = SearchBundle(emptyList(), emptyList(), emptyList(), emptyList(), null),
        )
      }
      return
    }
    searchJob =
      viewModelScope.launch {
        delay(350L)
        executeSearch(query)
      }
  }

  fun submitSearch() {
    searchJob?.cancel()
    val query = _searchState.value.query
    if (query.isBlank()) return
    viewModelScope.launch { executeSearch(query) }
  }

  private suspend fun executeSearch(query: String) {
    _searchState.update { it.copy(isSearching = true) }
    val result = repository.searchAllSources(query, _libraryState.value.localTracks)
    _searchState.update { it.copy(isSearching = false, bundle = result) }
  }

  fun playTracks(tracks: List<Track>, startIndex: Int = 0, openNowPlaying: Boolean = false) {
    if (tracks.isEmpty()) return
    playbackController.playTracks(tracks, startIndex)
    if (openNowPlaying) _isNowPlayingVisible.value = true
  }

  fun playTrack(track: Track, openNowPlaying: Boolean = true) {
    playbackController.playTracks(listOf(track), 0)
    if (openNowPlaying) _isNowPlayingVisible.value = true
  }

  fun togglePlayPause() = playbackController.togglePlayPause()

  fun skipNext() = playbackController.skipNext()

  fun skipPrevious() = playbackController.skipPrevious()

  fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)

  fun toggleShuffle() = playbackController.toggleShuffle()

  fun cycleRepeatMode() = playbackController.cycleRepeatMode()

  fun playQueueIndex(index: Int) = playbackController.playQueueIndex(index)

  fun removeFromQueue(index: Int) = playbackController.removeFromQueue(index)

  fun playNext(track: Track) {
    playbackController.playNext(track)
    showMessage("Playing \"${track.title}\" next")
  }

  fun addToQueue(track: Track) {
    playbackController.addToQueue(track)
    showMessage("Added \"${track.title}\" to queue")
  }

  fun setVolumeFraction(fraction: Float) = playbackController.setVolumeFraction(fraction)

  fun toggleMute() = playbackController.toggleMute()

  fun clearPlayerError() = playbackController.clearError()

  fun setNowPlayingVisible(visible: Boolean) {
    _isNowPlayingVisible.value = visible
  }

  fun openAddToPlaylistSheet(track: Track?) {
    _trackForPlaylistSheet.value = track
  }

  fun toggleFavorite(track: Track) {
    viewModelScope.launch {
      val added = repository.toggleFavorite(track)
      showMessage(
        if (added) "Saved \"${track.title}\" to Favorites"
        else "Removed \"${track.title}\" from Favorites"
      )
    }
  }

  fun createPlaylist(name: String, initialTrack: Track? = null) {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return
    viewModelScope.launch {
      val id = repository.createPlaylist(trimmed)
      if (initialTrack != null) {
        repository.addTrackToPlaylist(id, initialTrack)
        _trackForPlaylistSheet.value = null
        showMessage("Created \"$trimmed\" & added \"${initialTrack.title}\"")
      } else {
        showMessage("Playlist \"$trimmed\" created")
      }
    }
  }

  fun renamePlaylist(playlistId: Long, newName: String) {
    viewModelScope.launch {
      repository.renamePlaylist(playlistId, newName)
      showMessage("Playlist renamed")
    }
  }

  fun deletePlaylist(playlistId: Long) {
    viewModelScope.launch {
      repository.deletePlaylist(playlistId)
      showMessage("Playlist deleted")
    }
  }

  fun addTrackToPlaylist(playlistId: Long, playlistName: String, track: Track) {
    viewModelScope.launch {
      repository.addTrackToPlaylist(playlistId, track)
      _trackForPlaylistSheet.value = null
      showMessage("Added to \"$playlistName\"")
    }
  }

  fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
    viewModelScope.launch {
      repository.removeTrackFromPlaylist(playlistId, trackId)
      showMessage("Removed from playlist")
    }
  }

  fun observePlaylistDetail(playlistId: Long): Flow<PlaylistWithTracks?> =
    repository.observePlaylistWithTracks(playlistId)

  fun showMessage(message: String) {
    _snackbarMessage.value = message
  }

  fun consumeMessage() {
    _snackbarMessage.value = null
  }

  class Factory(
    private val repository: MusicRepository,
    private val playbackController: PlaybackController,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      MusicPlayerViewModel(repository, playbackController) as T
  }
}
