package com.example.playback

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.model.PlayerUiState
import com.example.model.RepeatModeOption
import com.example.model.Track
import com.example.model.TrackSource
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PlaybackController(
  private val context: Context,
  private val onTrackStarted: (Track) -> Unit,
  autoConnect: Boolean = false,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

  private val _state = MutableStateFlow(PlayerUiState(volumeFraction = currentSystemVolumeFraction()))
  val state: StateFlow<PlayerUiState> = _state.asStateFlow()

  private var controllerFuture: ListenableFuture<MediaController>? = null
  private var controller: MediaController? = null
  private var pendingAction: ((MediaController) -> Unit)? = null
  private var positionJob: Job? = null
  private var lastNonZeroVolumeFraction: Float = currentSystemVolumeFraction().coerceAtLeast(0.5f)
  private var lastRecordedTrackId: String? = null

  private val volumeReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        val fraction = currentSystemVolumeFraction()
        if (fraction > 0f) lastNonZeroVolumeFraction = fraction
        _state.update { it.copy(volumeFraction = fraction, isMuted = fraction <= 0.001f) }
      }
    }

  private val playerListener =
    object : Player.Listener {
      override fun onEvents(player: Player, events: Player.Events) {
        syncFromPlayer(player)
      }

      override fun onPlayerError(error: PlaybackException) {
        val friendly =
          when {
            error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
              error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
              "Network error while streaming audio. Check your connection."
            error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ||
              error.errorCode == PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
              "Audio file unavailable or permission denied."
            else -> "Playback error (${error.errorCodeName}). Try skipping to another track."
          }
        _state.update { it.copy(isBuffering = false, isPlaying = false, errorMessage = friendly) }
      }
    }

  init {
    if (autoConnect) connect()
    val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
    ContextCompat.registerReceiver(
      context,
      volumeReceiver,
      filter,
      ContextCompat.RECEIVER_EXPORTED,
    )
  }

  private val controllerListener =
    object : MediaController.Listener {
      override fun onDisconnected(controller: MediaController) {
        positionJob?.cancel()
        controller.removeListener(playerListener)
        if (this@PlaybackController.controller === controller) {
          this@PlaybackController.controller = null
          this@PlaybackController.controllerFuture = null
        }
        _state.update { it.copy(isPlaying = false, isBuffering = false) }
      }
    }

  fun connect() {
    if (controllerFuture != null) return
    if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
    val sessionToken =
      SessionToken(context, ComponentName(context, BhageshMusicService::class.java))
    val future =
      MediaController.Builder(context, sessionToken)
        .setListener(controllerListener)
        .buildAsync()
    controllerFuture = future
    future.addListener(
      {
        runCatching { future.get() }
          .onSuccess { mc ->
            controller = mc
            mc.addListener(playerListener)
            syncFromPlayer(mc)
            pendingAction?.let { action ->
              pendingAction = null
              action(mc)
            }
          }
          .onFailure {
            controllerFuture = null
            controller = null
            pendingAction = null
            _state.update {
              it.copy(errorMessage = "Unable to connect to audio playback service.")
            }
          }
      },
      MoreExecutors.directExecutor(),
    )
  }

  private fun withController(action: (MediaController) -> Unit) {
    val mc = controller
    if (mc != null && mc.isConnected) {
      action(mc)
    } else {
      controller = null
      pendingAction = action
      if (controllerFuture == null) connect()
    }
  }

  fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
    if (tracks.isEmpty()) return
    val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
    val mediaItems = tracks.map { it.toMediaItem() }
    _state.update { it.copy(errorMessage = null, queue = tracks, currentIndex = safeIndex) }
    withController { mc ->
      mc.setMediaItems(mediaItems, safeIndex, 0L)
      mc.prepare()
      mc.play()
      syncFromPlayer(mc)
    }
  }

  fun togglePlayPause() {
    withController { mc ->
      if (mc.isPlaying) {
        mc.pause()
      } else {
        if (mc.playbackState == Player.STATE_IDLE && mc.mediaItemCount > 0) {
          mc.prepare()
        }
        mc.play()
      }
    }
  }

  fun skipNext() {
    withController { mc ->
      if (mc.hasNextMediaItem()) {
        mc.seekToNextMediaItem()
        if (!mc.isPlaying) mc.play()
      } else if (mc.mediaItemCount > 0) {
        mc.seekToDefaultPosition(0)
        mc.play()
      }
    }
  }

  fun skipPrevious() {
    withController { mc ->
      if (mc.currentPosition > 4_000L) {
        mc.seekTo(0L)
      } else if (mc.hasPreviousMediaItem()) {
        mc.seekToPreviousMediaItem()
        if (!mc.isPlaying) mc.play()
      } else {
        mc.seekTo(0L)
      }
    }
  }

  fun seekTo(positionMs: Long) {
    withController { mc ->
      mc.seekTo(positionMs.coerceAtLeast(0L))
      _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }
  }

  fun toggleShuffle() {
    withController { mc -> mc.shuffleModeEnabled = !mc.shuffleModeEnabled }
  }

  fun cycleRepeatMode() {
    withController { mc ->
      mc.repeatMode =
        when (mc.repeatMode) {
          Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
          Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
          else -> Player.REPEAT_MODE_OFF
        }
    }
  }

  fun playQueueIndex(index: Int) {
    withController { mc ->
      if (index in 0 until mc.mediaItemCount) {
        mc.seekToDefaultPosition(index)
        mc.prepare()
        mc.play()
      }
    }
  }

  fun addToQueue(track: Track) {
    withController { mc ->
      mc.addMediaItem(track.toMediaItem())
      if (mc.mediaItemCount == 1) {
        mc.prepare()
        mc.play()
      }
      syncFromPlayer(mc)
    }
  }

  fun playNext(track: Track) {
    withController { mc ->
      if (mc.mediaItemCount == 0) {
        mc.setMediaItem(track.toMediaItem())
        mc.prepare()
        mc.play()
      } else {
        val insertIndex = (mc.currentMediaItemIndex + 1).coerceAtMost(mc.mediaItemCount)
        mc.addMediaItem(insertIndex, track.toMediaItem())
      }
      syncFromPlayer(mc)
    }
  }

  fun removeFromQueue(index: Int) {
    withController { mc ->
      if (index in 0 until mc.mediaItemCount) {
        mc.removeMediaItem(index)
        syncFromPlayer(mc)
      }
    }
  }

  fun setVolumeFraction(fraction: Float) {
    val clamped = fraction.coerceIn(0f, 1f)
    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val target = (clamped * max).roundToInt().coerceIn(0, max)
    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    if (clamped > 0f) lastNonZeroVolumeFraction = clamped
    _state.update { it.copy(volumeFraction = clamped, isMuted = target == 0) }
  }

  fun toggleMute() {
    val current = _state.value.volumeFraction
    if (_state.value.isMuted || current <= 0.001f) {
      setVolumeFraction(lastNonZeroVolumeFraction.coerceAtLeast(0.4f))
    } else {
      lastNonZeroVolumeFraction = current
      setVolumeFraction(0f)
    }
  }

  fun clearError() {
    _state.update { it.copy(errorMessage = null) }
  }

  private fun currentSystemVolumeFraction(): Float {
    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    return (current.toFloat() / max.toFloat()).coerceIn(0f, 1f)
  }

  private fun syncFromPlayer(player: Player) {
    val queue = (0 until player.mediaItemCount).mapNotNull { i -> player.getMediaItemAt(i).toTrack() }
    val currentIdx = player.currentMediaItemIndex.takeIf { it in queue.indices } ?: -1
    val currentTrack = queue.getOrNull(currentIdx)
    val duration =
      player.duration.takeIf { it > 0L && it != Long.MIN_VALUE }
        ?: currentTrack?.durationMs
        ?: 0L
    val repeat =
      when (player.repeatMode) {
        Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
        Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
        else -> RepeatModeOption.OFF
      }

    _state.update {
      it.copy(
        currentTrack = currentTrack,
        queue = queue,
        currentIndex = currentIdx,
        isPlaying = player.isPlaying,
        isBuffering = player.playbackState == Player.STATE_BUFFERING,
        positionMs = player.currentPosition.coerceAtLeast(0L),
        durationMs = duration.coerceAtLeast(0L),
        shuffleEnabled = player.shuffleModeEnabled,
        repeatMode = repeat,
      )
    }

    if (currentTrack != null && player.isPlaying && currentTrack.id != lastRecordedTrackId) {
      lastRecordedTrackId = currentTrack.id
      onTrackStarted(currentTrack)
    }

    if (player.isPlaying) {
      startPositionTicker()
    } else {
      positionJob?.cancel()
    }
  }

  private fun startPositionTicker() {
    if (positionJob?.isActive == true) return
    positionJob =
      scope.launch {
        while (isActive) {
          val mc = controller
          if (mc != null && mc.isPlaying) {
            val dur =
              mc.duration.takeIf { it > 0L && it != Long.MIN_VALUE }
                ?: _state.value.currentTrack?.durationMs
                ?: 0L
            _state.update {
              it.copy(
                positionMs = mc.currentPosition.coerceAtLeast(0L),
                durationMs = dur.coerceAtLeast(0L),
              )
            }
          }
          delay(350L)
        }
      }
  }

  fun release() {
    positionJob?.cancel()
    runCatching { context.unregisterReceiver(volumeReceiver) }
    controller?.removeListener(playerListener)
    controllerFuture?.let { MediaController.releaseFuture(it) }
    controllerFuture = null
    controller = null
  }
}

private const val EXTRA_TRACK_ID = "bhagesh_track_id"
private const val EXTRA_TRACK_SOURCE = "bhagesh_track_source"
private const val EXTRA_TRACK_GENRE = "bhagesh_track_genre"
private const val EXTRA_TRACK_DURATION = "bhagesh_track_duration"
private const val EXTRA_TRACK_URI = "bhagesh_track_uri"

fun Track.toMediaItem(): MediaItem {
  val extras =
    Bundle().apply {
      putString(EXTRA_TRACK_ID, id)
      putString(EXTRA_TRACK_SOURCE, source.name)
      putString(EXTRA_TRACK_GENRE, genre)
      putLong(EXTRA_TRACK_DURATION, durationMs)
      putString(EXTRA_TRACK_URI, streamUri)
    }
  val metadata =
    MediaMetadata.Builder()
      .setTitle(title)
      .setArtist(artist)
      .setAlbumTitle(album)
      .setArtworkUri(artworkUri?.let { Uri.parse(it) })
      .setExtras(extras)
      .build()

  return MediaItem.Builder()
    .setMediaId(id)
    .setUri(streamUri)
    .setMediaMetadata(metadata)
    .build()
}

fun MediaItem.toTrack(): Track? {
  val meta = mediaMetadata
  val extras = meta.extras
  val id = extras?.getString(EXTRA_TRACK_ID) ?: mediaId
  val uri = extras?.getString(EXTRA_TRACK_URI) ?: localConfiguration?.uri?.toString() ?: return null
  val sourceName = extras?.getString(EXTRA_TRACK_SOURCE) ?: TrackSource.ONLINE_AUDIUS.name
  val source = runCatching { TrackSource.valueOf(sourceName) }.getOrDefault(TrackSource.ONLINE_AUDIUS)
  return Track(
    id = id,
    title = meta.title?.toString()?.takeIf { it.isNotBlank() } ?: "Unknown Track",
    artist = meta.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Unknown Artist",
    album = meta.albumTitle?.toString()?.takeIf { it.isNotBlank() } ?: "Single",
    durationMs = extras?.getLong(EXTRA_TRACK_DURATION) ?: 0L,
    streamUri = uri,
    artworkUri = meta.artworkUri?.toString(),
    genre = extras?.getString(EXTRA_TRACK_GENRE),
    source = source,
  )
}
