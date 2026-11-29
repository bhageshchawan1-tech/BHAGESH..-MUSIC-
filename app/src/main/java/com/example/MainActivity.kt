package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.playback.BhageshMusicService
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.MiniPlayerBar
import com.example.ui.navigation.DiscoverRoute
import com.example.ui.navigation.LibraryRoute
import com.example.ui.navigation.PlaylistDetailRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.BhageshMusicTheme
import com.example.ui.theme.BrightLavender
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftViolet

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val app = application as BhageshMusicApp
    val factory =
      MusicPlayerViewModel.Factory(
        repository = app.container.repository,
        playbackController = app.container.playbackController,
      )
    val openPlayerInitially = intent?.getBooleanExtra(BhageshMusicService.EXTRA_OPEN_PLAYER, false) == true

    setContent {
      BhageshMusicTheme {
        val vm: MusicPlayerViewModel = viewModel(factory = factory)
        LaunchedEffect(openPlayerInitially) {
          if (openPlayerInitially) vm.setNowPlayingVisible(true)
        }
        BhageshMusicRoot(viewModel = vm)
      }
    }
  }

  override fun onStart() {
    super.onStart()
    (application as BhageshMusicApp).container.playbackController.connect()
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
  }
}

private data class TopDestination(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val route: Any,
  val tag: String,
)

@Composable
fun BhageshMusicRoot(viewModel: MusicPlayerViewModel) {
  val context = LocalContext.current
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = backStackEntry?.destination

  val discoverState by viewModel.discoverState.collectAsStateWithLifecycle()
  val searchState by viewModel.searchState.collectAsStateWithLifecycle()
  val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
  val playerState by viewModel.playerState.collectAsStateWithLifecycle()
  val favorites by viewModel.favorites.collectAsStateWithLifecycle()
  val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
  val recentTracks by viewModel.recentTracks.collectAsStateWithLifecycle()
  val playlists by viewModel.playlists.collectAsStateWithLifecycle()
  val isNowPlayingVisible by viewModel.isNowPlayingVisible.collectAsStateWithLifecycle()
  val trackForPlaylistSheet by viewModel.trackForPlaylistSheet.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  val audioPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      viewModel.onAudioPermissionResult(granted)
    }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

  val pickAudioLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        runCatching {
          context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
          )
        }
        viewModel.onPickedAudioFile(uri)
      }
    }

  // Request notification permission once when playback starts on Android 13+
  LaunchedEffect(playerState.isPlaying) {
    if (
      playerState.isPlaying &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  LaunchedEffect(snackbarMessage) {
    val msg = snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.consumeMessage()
  }

  LaunchedEffect(playerState.errorMessage) {
    val err = playerState.errorMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(err)
    viewModel.clearPlayerError()
  }

  val topDestinations =
    listOf(
      TopDestination("Discover", Icons.Rounded.Explore, Icons.Outlined.Explore, DiscoverRoute, "nav_discover"),
      TopDestination("Search", Icons.Rounded.Search, Icons.Outlined.Search, SearchRoute, "nav_search"),
      TopDestination("Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, LibraryRoute, "nav_library"),
    )

  fun navigateToTopLevel(route: Any) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(ElectricPurple.copy(alpha = 0.14f), ObsidianVoid, DeepSpaceSurface)
          )
        )
  ) {
    val isWideScreen = maxWidth >= 600.dp
    val hasMiniPlayer = playerState.currentTrack != null
    val extraBottomPadding = if (hasMiniPlayer) 86.dp else 12.dp

    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!isWideScreen) {
          Column(modifier = Modifier.fillMaxWidth()) {
            playerState.currentTrack?.let { currentTrack ->
              MiniPlayerBar(
                track = currentTrack,
                isPlaying = playerState.isPlaying,
                isBuffering = playerState.isBuffering,
                positionMs = playerState.positionMs,
                durationMs = playerState.durationMs,
                onOpenNowPlaying = { viewModel.setNowPlayingVisible(true) },
                onTogglePlayPause = viewModel::togglePlayPause,
                onSkipNext = viewModel::skipNext,
              )
            }
            NavigationBar(
              containerColor = MidnightCard.copy(alpha = 0.96f),
              windowInsets = WindowInsets.navigationBars,
            ) {
              topDestinations.forEach { dest ->
                val selected =
                  when (dest.route) {
                    is DiscoverRoute -> currentDestination?.hasRoute<DiscoverRoute>() == true
                    is SearchRoute -> currentDestination?.hasRoute<SearchRoute>() == true
                    is LibraryRoute ->
                      currentDestination?.hasRoute<LibraryRoute>() == true ||
                        currentDestination?.hasRoute<PlaylistDetailRoute>() == true
                    else -> false
                  }
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateToTopLevel(dest.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                      contentDescription = dest.label,
                    )
                  },
                  label = { Text(dest.label) },
                  colors =
                    NavigationBarItemDefaults.colors(
                      selectedIconColor = BrightLavender,
                      selectedTextColor = BrightLavender,
                      indicatorColor = NeonViolet.copy(alpha = 0.25f),
                      unselectedIconColor = MutedPlum,
                      unselectedTextColor = MutedPlum,
                    ),
                  modifier = Modifier.testTag(dest.tag),
                )
              }
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (isWideScreen) {
          NavigationRail(
            containerColor = MidnightCard.copy(alpha = 0.95f),
            modifier = Modifier.fillMaxHeight(),
          ) {
            topDestinations.forEach { dest ->
              val selected =
                when (dest.route) {
                  is DiscoverRoute -> currentDestination?.hasRoute<DiscoverRoute>() == true
                  is SearchRoute -> currentDestination?.hasRoute<SearchRoute>() == true
                  is LibraryRoute ->
                    currentDestination?.hasRoute<LibraryRoute>() == true ||
                      currentDestination?.hasRoute<PlaylistDetailRoute>() == true
                  else -> false
                }
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTopLevel(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = BrightLavender,
                    selectedTextColor = BrightLavender,
                    indicatorColor = NeonViolet.copy(alpha = 0.25f),
                    unselectedIconColor = MutedPlum,
                    unselectedTextColor = MutedPlum,
                  ),
                modifier = Modifier.testTag(dest.tag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
          Box(modifier = Modifier.widthIn(max = 880.dp).fillMaxSize()) {
            NavHost(
              navController = navController,
              startDestination = DiscoverRoute,
              modifier = Modifier.fillMaxSize(),
            ) {
              composable<DiscoverRoute> {
                DiscoverScreen(
                  state = discoverState,
                  recentTracks = recentTracks,
                  currentTrackId = playerState.currentTrack?.id,
                  isPlaying = playerState.isPlaying,
                  favoriteIds = favoriteIds,
                  onSelectGenre = { genre -> viewModel.refreshDiscover(genre) },
                  onRefresh = { viewModel.refreshDiscover() },
                  onPlayTracks = { tracks, index -> viewModel.playTracks(tracks, index) },
                  onToggleFavorite = viewModel::toggleFavorite,
                  onAddToPlaylist = { track -> viewModel.openAddToPlaylistSheet(track) },
                  onPlayNext = viewModel::playNext,
                  onAddToQueue = viewModel::addToQueue,
                  bottomContentPadding = if (isWideScreen) extraBottomPadding else 8.dp,
                )
              }

              composable<SearchRoute> {
                SearchScreen(
                  state = searchState,
                  currentTrackId = playerState.currentTrack?.id,
                  isPlaying = playerState.isPlaying,
                  favoriteIds = favoriteIds,
                  onQueryChange = viewModel::onSearchQueryChanged,
                  onSubmitSearch = viewModel::submitSearch,
                  onPlayTracks = { tracks, index -> viewModel.playTracks(tracks, index) },
                  onToggleFavorite = viewModel::toggleFavorite,
                  onAddToPlaylist = { track -> viewModel.openAddToPlaylistSheet(track) },
                  onPlayNext = viewModel::playNext,
                  onAddToQueue = viewModel::addToQueue,
                  bottomContentPadding = if (isWideScreen) extraBottomPadding else 8.dp,
                )
              }

              composable<LibraryRoute> {
                LibraryScreen(
                  libraryState = libraryState,
                  favorites = favorites,
                  playlists = playlists,
                  currentTrackId = playerState.currentTrack?.id,
                  isPlaying = playerState.isPlaying,
                  favoriteIds = favoriteIds,
                  onRequestAudioPermission = {
                    audioPermissionLauncher.launch(viewModel.requiredAudioPermission())
                  },
                  onPickAudioFile = { pickAudioLauncher.launch(arrayOf("audio/*")) },
                  onRefreshLocal = viewModel::refreshLocalLibrary,
                  onPlayTracks = { tracks, index -> viewModel.playTracks(tracks, index) },
                  onToggleFavorite = viewModel::toggleFavorite,
                  onAddToPlaylist = { track -> viewModel.openAddToPlaylistSheet(track) },
                  onPlayNext = viewModel::playNext,
                  onAddToQueue = viewModel::addToQueue,
                  onCreatePlaylist = { name -> viewModel.createPlaylist(name) },
                  onRenamePlaylist = viewModel::renamePlaylist,
                  onDeletePlaylist = viewModel::deletePlaylist,
                  onOpenPlaylist = { playlistId ->
                    navController.navigate(PlaylistDetailRoute(playlistId))
                  },
                  bottomContentPadding = if (isWideScreen) extraBottomPadding else 8.dp,
                )
              }

              composable<PlaylistDetailRoute> { entry ->
                val route = entry.toRoute<PlaylistDetailRoute>()
                val playlistFlow =
                  remember(route.playlistId) { viewModel.observePlaylistDetail(route.playlistId) }
                val playlist by playlistFlow.collectAsStateWithLifecycle(initialValue = null)

                PlaylistDetailScreen(
                  playlist = playlist,
                  currentTrackId = playerState.currentTrack?.id,
                  isPlaying = playerState.isPlaying,
                  favoriteIds = favoriteIds,
                  onBack = { navController.popBackStack() },
                  onPlayTracks = { tracks, index -> viewModel.playTracks(tracks, index) },
                  onToggleFavorite = viewModel::toggleFavorite,
                  onAddToPlaylist = { track -> viewModel.openAddToPlaylistSheet(track) },
                  onPlayNext = viewModel::playNext,
                  onAddToQueue = viewModel::addToQueue,
                  onRemoveFromPlaylist = { trackId ->
                    viewModel.removeTrackFromPlaylist(route.playlistId, trackId)
                  },
                  bottomContentPadding = if (isWideScreen) extraBottomPadding else 8.dp,
                )
              }
            }

            if (isWideScreen && playerState.currentTrack != null) {
              MiniPlayerBar(
                track = playerState.currentTrack!!,
                isPlaying = playerState.isPlaying,
                isBuffering = playerState.isBuffering,
                positionMs = playerState.positionMs,
                durationMs = playerState.durationMs,
                onOpenNowPlaying = { viewModel.setNowPlayingVisible(true) },
                onTogglePlayPause = viewModel::togglePlayPause,
                onSkipNext = viewModel::skipNext,
                modifier =
                  Modifier.align(Alignment.BottomCenter)
                    .widthIn(max = 620.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
              )
            }
          }
        }
      }
    }

    AnimatedVisibility(
      visible = isNowPlayingVisible && playerState.currentTrack != null,
      enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
      exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
    ) {
      val activeTrack = playerState.currentTrack
      if (activeTrack != null) {
        NowPlayingSheet(
          state = playerState,
          isFavorite = favoriteIds.contains(activeTrack.id),
          onClose = { viewModel.setNowPlayingVisible(false) },
          onTogglePlayPause = viewModel::togglePlayPause,
          onSkipNext = viewModel::skipNext,
          onSkipPrevious = viewModel::skipPrevious,
          onSeekTo = viewModel::seekTo,
          onToggleShuffle = viewModel::toggleShuffle,
          onCycleRepeat = viewModel::cycleRepeatMode,
          onToggleFavorite = viewModel::toggleFavorite,
          onAddToPlaylist = { track -> viewModel.openAddToPlaylistSheet(track) },
          onVolumeChange = viewModel::setVolumeFraction,
          onToggleMute = viewModel::toggleMute,
          onPlayQueueIndex = viewModel::playQueueIndex,
          onRemoveQueueIndex = viewModel::removeFromQueue,
        )
      }
    }

    trackForPlaylistSheet?.let { track ->
      AddToPlaylistSheet(
        track = track,
        playlists = playlists,
        onDismiss = { viewModel.openAddToPlaylistSheet(null) },
        onSelectPlaylist = { pl -> viewModel.addTrackToPlaylist(pl.id, pl.name, track) },
        onCreateNewPlaylist = { name -> viewModel.createPlaylist(name, initialTrack = track) },
      )
    }
  }
}
