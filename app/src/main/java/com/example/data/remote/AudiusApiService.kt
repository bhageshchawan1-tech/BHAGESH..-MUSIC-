package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url

interface AudiusApiService {
  @GET("https://api.audius.co/")
  suspend fun getDiscoveryNodes(): AudiusDiscoveryResponse

  @GET
  suspend fun getTrendingTracks(
    @Url url: String,
    @Query("genre") genre: String? = null,
    @Query("time") time: String = "week",
    @Query("limit") limit: Int = 30,
    @Query("app_name") appName: String = "BHAGESH_MUSIC",
  ): AudiusTracksResponse

  @GET
  suspend fun searchTracks(
    @Url url: String,
    @Query("query") query: String,
    @Query("limit") limit: Int = 30,
    @Query("app_name") appName: String = "BHAGESH_MUSIC",
  ): AudiusTracksResponse
}
