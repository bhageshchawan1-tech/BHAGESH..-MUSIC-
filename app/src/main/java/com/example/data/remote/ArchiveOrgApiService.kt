package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class ArchiveSearchResponse(val response: ArchiveDocsContainer? = null)

@JsonClass(generateAdapter = true)
data class ArchiveDocsContainer(val docs: List<ArchiveDocDto>? = null)

@JsonClass(generateAdapter = true)
data class ArchiveDocDto(
  val identifier: String? = null,
  val title: Any? = null,
  val creator: Any? = null,
  val album: Any? = null,
) {
  fun resolvedTitle(): String = extractString(title).ifBlank { identifier.orEmpty() }

  fun resolvedArtist(): String = extractString(creator).ifBlank { "Open Audio Archive" }

  fun resolvedAlbum(): String = extractString(album).ifBlank { "Internet Archive" }

  private fun extractString(raw: Any?): String =
    when (raw) {
      is String -> raw.trim()
      is List<*> -> raw.firstOrNull()?.toString()?.trim().orEmpty()
      else -> ""
    }
}

@JsonClass(generateAdapter = true)
data class ArchiveMetadataResponse(val files: List<ArchiveFileDto>? = null)

@JsonClass(generateAdapter = true)
data class ArchiveFileDto(
  val name: String? = null,
  val format: String? = null,
  val length: String? = null,
) {
  fun durationMs(): Long {
    val raw = length ?: return 0L
    val asDouble = raw.toDoubleOrNull()
    if (asDouble != null) return (asDouble * 1000.0).toLong().coerceAtLeast(0L)
    val parts = raw.split(":").mapNotNull { it.toDoubleOrNull() }
    return when (parts.size) {
      2 -> ((parts[0] * 60 + parts[1]) * 1000).toLong()
      3 -> ((parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000).toLong()
      else -> 0L
    }
  }
}

interface ArchiveOrgApiService {
  @GET("advancedsearch.php")
  suspend fun searchOpenAudio(
    @Query("q") query: String,
    @Query("fl[]") fields: List<String> = listOf("identifier", "title", "creator", "album"),
    @Query("sort[]") sort: String = "downloads desc",
    @Query("rows") rows: Int = 12,
    @Query("output") output: String = "json",
  ): ArchiveSearchResponse

  @GET("metadata/{identifier}")
  suspend fun getItemMetadata(@Path("identifier") identifier: String): ArchiveMetadataResponse
}
