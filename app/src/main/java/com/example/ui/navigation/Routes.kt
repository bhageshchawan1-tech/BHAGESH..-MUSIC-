package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object DiscoverRoute

@Serializable data object SearchRoute

@Serializable data object LibraryRoute

@Serializable data class PlaylistDetailRoute(val playlistId: Long)
