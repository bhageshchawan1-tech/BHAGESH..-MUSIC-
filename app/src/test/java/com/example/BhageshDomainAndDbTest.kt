package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BhageshDatabase
import com.example.data.local.FavoriteTrackEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.remote.AudiusTrackDto
import com.example.data.remote.AudiusUserDto
import com.example.data.remote.WikimediaExtMetadataDto
import com.example.data.remote.WikimediaImageInfoDto
import com.example.data.remote.WikimediaMetaValueDto
import com.example.data.remote.WikimediaPageDto
import com.example.data.repository.MusicRepository
import com.example.model.Track
import com.example.model.TrackSource
import com.example.playback.toMediaItem
import com.example.playback.toTrack
import com.example.ui.components.formatDuration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BhageshDomainAndDbTest {

  private lateinit var db: BhageshDatabase

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, BhageshDatabase::class.java).allowMainThreadQueries().build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `formatDuration renders mm ss and hh mm ss accurately`() {
    assertEquals("0:00", formatDuration(0L))
    assertEquals("0:05", formatDuration(5_000L))
    assertEquals("3:42", formatDuration(222_000L))
    assertEquals("1:01:05", formatDuration(3_665_000L))
  }

  @Test
  fun `track toMediaItem roundtrip preserves metadata`() {
    val original =
      Track(
        id = "audius_123",
        title = "Midnight Pulse",
        artist = "Neon Horizon",
        album = "Obsidian Waves",
        durationMs = 195_000L,
        streamUri = "https://api.audius.co/v1/tracks/123/stream?app_name=BHAGESH_MUSIC",
        artworkUri = "https://example.com/art.jpg",
        genre = "Electronic",
        source = TrackSource.ONLINE_AUDIUS,
      )
    val mediaItem = original.toMediaItem()
    val restored = mediaItem.toTrack()
    assertNotNull(restored)
    assertEquals(original.id, restored?.id)
    assertEquals(original.title, restored?.title)
    assertEquals(original.artist, restored?.artist)
    assertEquals(original.album, restored?.album)
    assertEquals(original.durationMs, restored?.durationMs)
    assertEquals(original.streamUri, restored?.streamUri)
    assertEquals(original.source, restored?.source)
  }

  @Test
  fun `room favorites and playlists crud works end to end`() = runTest {
    val dao = db.musicDao()
    val track =
      Track(
        id = "local_42",
        title = "Acoustic Sky",
        artist = "Bhagesh Studio",
        album = "Demos",
        durationMs = 140_000L,
        streamUri = "content://media/external/audio/media/42",
        source = TrackSource.LOCAL_DEVICE,
      )

    dao.insertFavorite(FavoriteTrackEntity.fromTrack(track))
    assertTrue(dao.isFavorite(track.id))
    assertEquals(1, dao.observeFavorites().first().size)

    val playlistId = dao.insertPlaylist(PlaylistEntity(name = "Night Drive"))
    dao.insertTrackIntoPlaylist(PlaylistTrackEntity.fromTrack(playlistId, track))
    val playlistTracks = dao.observeTracksForPlaylist(playlistId).first()
    assertEquals(1, playlistTracks.size)
    assertEquals("Acoustic Sky", playlistTracks.first().title)

    dao.removeTrackFromPlaylist(playlistId, track.id)
    assertTrue(dao.observeTracksForPlaylist(playlistId).first().isEmpty())

    dao.deleteFavorite(track.id)
    assertFalse(dao.isFavorite(track.id))
  }

  @Test
  fun `artist and album grouping aggregates tracks accurately`() {
    val tracks =
      listOf(
        Track("1", "Track A", "Artist One", "Album X", 120_000L, "uri://1", source = TrackSource.LOCAL_DEVICE),
        Track("2", "Track B", "Artist One", "Album X", 130_000L, "uri://2", source = TrackSource.LOCAL_DEVICE),
        Track("3", "Track C", "Artist Two", "Album Y", 140_000L, "uri://3", source = TrackSource.ONLINE_AUDIUS),
      )
    val artists = MusicRepository.buildArtistSummaries(tracks)
    val albums = MusicRepository.buildAlbumSummaries(tracks)
    assertEquals(2, artists.size)
    assertEquals("Artist One", artists.first().name)
    assertEquals(2, artists.first().trackCount)
    assertEquals(2, albums.size)
  }

  @Test
  fun `wikimedia commons dto maps playable banjara song and skips images`() {
    val songPage =
      WikimediaPageDto(
        pageid = 9001L,
        title = "File:Lambani_Folk_Song_1.webm",
        imageinfo =
          listOf(
            WikimediaImageInfoDto(
              url = "https://upload.wikimedia.org/wikipedia/commons/example/Lambani_Folk_Song_1.webm",
              thumburl = "https://upload.wikimedia.org/wikipedia/commons/thumb/example/thumb.jpg",
              mime = "video/webm",
              duration = 142.5,
              extmetadata =
                WikimediaExtMetadataDto(
                  artist = WikimediaMetaValueDto("<span>Rukumavva &amp; Team</span>"),
                  objectName = WikimediaMetaValueDto("Lambani Folk Song 1"),
                  licenseShortName = WikimediaMetaValueDto("CC0"),
                ),
            )
          ),
      )

    val track = songPage.toTrack(defaultGenre = "Banjara / Lambani")
    assertNotNull(track)
    assertEquals("Lambani Folk Song 1", track?.title)
    assertEquals("Rukumavva & Team", track?.artist)
    assertEquals(142_500L, track?.durationMs)
    assertEquals(TrackSource.ONLINE_COMMONS, track?.source)
    assertEquals("Banjara / Lambani", track?.genre)

    val imagePage =
      WikimediaPageDto(
        pageid = 9002L,
        title = "File:Lamani_song_2_recording.jpg",
        imageinfo =
          listOf(
            WikimediaImageInfoDto(
              url = "https://upload.wikimedia.org/wikipedia/commons/example/photo.jpg",
              mime = "image/jpeg",
            )
          ),
      )
    assertEquals(null, imagePage.toTrack())
  }

  @Test
  fun `audius dto handles nullable api fields safely`() {
    val dto =
      AudiusTrackDto(
        id = "track_99",
        title = "Banjara Dawn",
        duration = 123.5,
        genre = null,
        user = AudiusUserDto(id = null, name = null, handle = null),
        playCount = null,
        isStreamable = true,
      )
    val track = dto.toTrack("https://api.audius.co/")
    assertNotNull(track)
    assertEquals("audius_track_99", track?.id)
    assertEquals("Independent Artist", track?.artist)
    assertEquals(123_500L, track?.durationMs)
    assertEquals(0L, track?.playCount)
  }
}
