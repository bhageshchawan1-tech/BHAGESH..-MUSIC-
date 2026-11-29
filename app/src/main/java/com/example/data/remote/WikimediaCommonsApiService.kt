package com.example.data.remote

import com.example.model.Track
import com.example.model.TrackSource
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class WikimediaQueryResponse(val query: WikimediaQueryContainer? = null)

@JsonClass(generateAdapter = true)
data class WikimediaQueryContainer(val pages: Map<String, WikimediaPageDto>? = null)

@JsonClass(generateAdapter = true)
data class WikimediaPageDto(
  val pageid: Long = 0L,
  val title: String = "",
  val imageinfo: List<WikimediaImageInfoDto>? = null,
) {
  fun toTrack(defaultGenre: String? = null): Track? {
    val info = imageinfo?.firstOrNull() ?: return null
    val url = info.url?.takeIf { it.startsWith("https://") } ?: return null
    val mime = info.mime.orEmpty().lowercase()
    val isPlayableMedia =
      mime.startsWith("audio/") || mime == "video/webm" || mime == "application/ogg"
    if (!isPlayableMedia) return null

    val cleanTitle =
      info.extmetadata?.objectName?.cleanText()?.takeIf { it.isNotBlank() }
        ?: title
          .removePrefix("File:")
          .substringBeforeLast('.')
          .replace('_', ' ')
          .trim()

    if (cleanTitle.isBlank()) return null

    val artist =
      info.extmetadata?.artist?.cleanText()?.takeIf { it.isNotBlank() }
        ?: "Banjara Community Archive"

    val license = info.extmetadata?.licenseShortName?.cleanText()
    val genre =
      defaultGenre ?: if (!license.isNullOrBlank()) "Open Folk ($license)" else "Open Folk"

    return Track(
      id = "commons_${pageid}_${title.hashCode()}",
      title = cleanTitle,
      artist = artist,
      album = "Wikimedia Commons Open Audio",
      durationMs = (info.duration ?: 0.0).let { (it * 1000.0).toLong().coerceAtLeast(0L) },
      streamUri = url,
      artworkUri = info.thumburl?.takeIf { it.startsWith("https://") },
      genre = genre,
      source = TrackSource.ONLINE_COMMONS,
    )
  }
}

@JsonClass(generateAdapter = true)
data class WikimediaImageInfoDto(
  val url: String? = null,
  val thumburl: String? = null,
  val mime: String? = null,
  val duration: Double? = null,
  val extmetadata: WikimediaExtMetadataDto? = null,
)

@JsonClass(generateAdapter = true)
data class WikimediaExtMetadataDto(
  @Json(name = "Artist") val artist: WikimediaMetaValueDto? = null,
  @Json(name = "ObjectName") val objectName: WikimediaMetaValueDto? = null,
  @Json(name = "LicenseShortName") val licenseShortName: WikimediaMetaValueDto? = null,
)

@JsonClass(generateAdapter = true)
data class WikimediaMetaValueDto(val value: String? = null) {
  fun cleanText(): String =
    value
      .orEmpty()
      .replace(Regex("<[^>]*>"), " ")
      .replace("&amp;", "&")
      .replace("&quot;", "\"")
      .replace("&#039;", "'")
      .replace(Regex("\\s+"), " ")
      .trim()
      .take(90)
}

interface WikimediaCommonsApiService {
  @GET("w/api.php")
  suspend fun searchMediaFiles(
    @Query("action") action: String = "query",
    @Query("format") format: String = "json",
    @Query("generator") generator: String = "search",
    @Query("gsrnamespace") gsrnamespace: Int = 6,
    @Query("gsrsearch") query: String,
    @Query("gsrlimit") limit: Int = 20,
    @Query("prop") prop: String = "imageinfo",
    @Query("iiprop") iiprop: String = "url|mime|size|extmetadata",
    @Query("iiurlwidth") thumbWidth: Int = 480,
  ): WikimediaQueryResponse

  @GET("w/api.php")
  suspend fun getFilesByTitles(
    @Query("action") action: String = "query",
    @Query("format") format: String = "json",
    @Query("titles") titles: String,
    @Query("prop") prop: String = "imageinfo",
    @Query("iiprop") iiprop: String = "url|mime|size|extmetadata",
    @Query("iiurlwidth") thumbWidth: Int = 480,
  ): WikimediaQueryResponse
}
