package com.example.data.device

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import com.example.model.Track
import com.example.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalAudioScanner(private val context: Context) {

  fun requiredAudioPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      Manifest.permission.READ_MEDIA_AUDIO
    } else {
      Manifest.permission.READ_EXTERNAL_STORAGE
    }

  fun hasAudioPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, requiredAudioPermission()) ==
      PackageManager.PERMISSION_GRANTED

  suspend fun scanDeviceAudio(): List<Track> =
    withContext(Dispatchers.IO) {
      if (!hasAudioPermission()) return@withContext emptyList()

      val tracks = mutableListOf<Track>()
      val collection =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
          MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

      val projection =
        arrayOf(
          MediaStore.Audio.Media._ID,
          MediaStore.Audio.Media.TITLE,
          MediaStore.Audio.Media.ARTIST,
          MediaStore.Audio.Media.ALBUM,
          MediaStore.Audio.Media.ALBUM_ID,
          MediaStore.Audio.Media.DURATION,
          MediaStore.Audio.Media.IS_MUSIC,
        )

      val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 5000"
      val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

      runCatching {
        context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
          val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
          val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
          val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
          val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
          val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
          val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

          while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown Title"
            val artist =
              cursor.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                ?: "Unknown Artist"
            val album =
              cursor.getString(albumCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                ?: "Local Audio"
            val albumId = cursor.getLong(albumIdCol)
            val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)
            val contentUri =
              ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
            val artworkUri =
              if (albumId > 0L) {
                ContentUris.withAppendedId(
                  Uri.parse("content://media/external/audio/albumart"),
                  albumId,
                ).toString()
              } else {
                null
              }

            tracks.add(
              Track(
                id = "local_$id",
                title = title,
                artist = artist,
                album = album,
                durationMs = durationMs,
                streamUri = contentUri.toString(),
                artworkUri = artworkUri,
                genre = "On Device",
                source = TrackSource.LOCAL_DEVICE,
              )
            )
          }
        }
      }

      tracks
    }

  suspend fun trackFromPickedUri(uri: Uri): Track? =
    withContext(Dispatchers.IO) {
      runCatching {
          var displayName: String? = null
          context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
              val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
              if (idx >= 0) displayName = c.getString(idx)
            }
          }

          val retriever = MediaMetadataRetriever()
          try {
            retriever.setDataSource(context, uri)
            val title =
              retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf {
                it.isNotBlank()
              } ?: displayName?.substringBeforeLast('.') ?: "Local Audio File"
            val artist =
              retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf {
                it.isNotBlank()
              } ?: "Device Storage"
            val album =
              retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf {
                it.isNotBlank()
              } ?: "Picked Files"
            val durationMs =
              retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L) ?: 0L

            Track(
              id = "picked_${uri.toString().hashCode()}",
              title = title,
              artist = artist,
              album = album,
              durationMs = durationMs,
              streamUri = uri.toString(),
              artworkUri = null,
              genre = "On Device",
              source = TrackSource.LOCAL_DEVICE,
            )
          } finally {
            runCatching { retriever.release() }
          }
        }
        .getOrNull()
    }
}
