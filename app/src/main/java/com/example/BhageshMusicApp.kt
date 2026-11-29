package com.example

import android.app.Application
import com.example.data.device.LocalAudioScanner
import com.example.data.local.BhageshDatabase
import com.example.data.remote.NetworkModule
import com.example.data.repository.MusicRepository
import com.example.playback.PlaybackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BhageshMusicApp : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
  }
}

class AppContainer(application: Application) {
  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  val database: BhageshDatabase by lazy { BhageshDatabase.getInstance(application) }

  val localAudioScanner: LocalAudioScanner by lazy { LocalAudioScanner(application) }

  val repository: MusicRepository by lazy {
    MusicRepository(
      audiusApi = NetworkModule.audiusApi,
      archiveApi = NetworkModule.archiveOrgApi,
      wikimediaApi = NetworkModule.wikimediaApi,
      localScanner = localAudioScanner,
      musicDao = database.musicDao(),
    )
  }

  val playbackController: PlaybackController by lazy {
    PlaybackController(
      context = application,
      onTrackStarted = { track ->
        appScope.launch { runCatching { repository.recordPlayback(track) } }
      },
    )
  }
}
