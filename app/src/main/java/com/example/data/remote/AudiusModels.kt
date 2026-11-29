package com.example.data.remote

import com.example.model.Track
import com.example.model.TrackSource
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AudiusDiscoveryResponse(val data: List<String>? = null)

@JsonClass(generateAdapter = true)
data class AudiusTracksResponse(val data: List<AudiusTrackDto>? = null)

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
  val id: String? = null,
  val name: String? = null,
  val handle: String? = null,
  @Json(name = "profile_picture") val profilePicture: AudiusArtworkDto? = null,
)

@JsonClass(generateAdapter = true)
data class AudiusTrackDto(
  val id: String? = null,
  val title: String? = null,
  val duration: Double? = null,
  val genre: String? = null,
  val mood: String? = null,
  val artwork: AudiusArtworkDto? = null,
  val user: AudiusUserDto? = null,
  @Json(name = "play_count") val playCount: Long? = null,
  @Json(name = "is_streamable") val isStreamable: Boolean? = true,
) {
  fun toTrack(baseHost: String): Track? {
    val safeId = id?.trim().orEmpty()
    val safeTitle = title?.trim().orEmpty()
    if (safeId.isBlank() || safeTitle.isBlank() || isStreamable == false) return null
    val normalizedHost = baseHost.trimEnd('/')
    val durationSec = (duration ?: 0.0).coerceAtLeast(0.0)
    return Track(
      id = "audius_$safeId",
      title = safeTitle,
      artist = user?.name?.takeIf { it.isNotBlank() } ?: "Independent Artist",
      album = genre?.takeIf { it.isNotBlank() } ?: "Audius Singles",
      durationMs = (durationSec * 1000.0).toLong(),
      streamUri = "$normalizedHost/v1/tracks/$safeId/stream?app_name=BHAGESH_MUSIC",
      artworkUri = artwork?.bestUrl() ?: user?.profilePicture?.bestUrl(),
      genre = genre,
      source = TrackSource.ONLINE_AUDIUS,
      playCount = playCount ?: 0L,
    )
  }
}
