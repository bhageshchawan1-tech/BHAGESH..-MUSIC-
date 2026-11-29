package com.example.data.remote

import com.example.model.Track
import com.example.model.TrackSource
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AudiusDiscoveryResponse(val data: List<String> = emptyList())

@JsonClass(generateAdapter = true)
data class AudiusTracksResponse(val data: List<AudiusTrackDto> = emptyList())

@JsonClass(generateAdapter = true)
data class AudiusArtworkDto(
  @Json(name = "150x150") val small: String? = null,
  @Json(name = "480x480") val medium: String? = null,
  @Json(name = "1000x1000") val large: String? = null,
) {
  fun bestUrl(): String? = medium ?: large ?: small
}

@JsonClass(generateAdapter = true)
data class AudiusUserDto(
  val id: String = "",
  val name: String = "Independent Artist",
  val handle: String = "",
  @Json(name = "profile_picture") val profilePicture: AudiusArtworkDto? = null,
)

@JsonClass(generateAdapter = true)
data class AudiusTrackDto(
  val id: String = "",
  val title: String = "",
  val duration: Long = 0L,
  val genre: String? = null,
  val mood: String? = null,
  val artwork: AudiusArtworkDto? = null,
  val user: AudiusUserDto? = null,
  @Json(name = "play_count") val playCount: Long = 0L,
  @Json(name = "is_streamable") val isStreamable: Boolean? = true,
) {
  fun toTrack(baseHost: String): Track? {
    if (id.isBlank() || title.isBlank() || isStreamable == false) return null
    val normalizedHost = baseHost.trimEnd('/')
    return Track(
      id = "audius_$id",
      title = title.trim(),
      artist = user?.name?.takeIf { it.isNotBlank() } ?: "Independent Artist",
      album = genre?.takeIf { it.isNotBlank() } ?: "Audius Singles",
      durationMs = (duration.coerceAtLeast(0L)) * 1000L,
      streamUri = "$normalizedHost/v1/tracks/$id/stream?app_name=BHAGESH_MUSIC",
      artworkUri = artwork?.bestUrl() ?: user?.profilePicture?.bestUrl(),
      genre = genre,
      source = TrackSource.ONLINE_AUDIUS,
      playCount = playCount,
    )
  }
}
