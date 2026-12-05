package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("RETUMBÓN RD", appName)
  }

  @Test
  fun `track high resolution detection distinguishes lossless from mp3`() {
    val flacTrack = Track(
      id = 1L,
      title = "Tema Lossless",
      artist = "Artista",
      album = "Disco",
      albumId = 10L,
      durationMs = 180_000L,
      contentUri = Uri.parse("content://media/external/audio/media/1"),
      albumArtUri = null,
      formatLabel = "FLAC",
      filePath = "/storage/emulated/0/Music/tema.flac",
      folderName = "Music",
      sampleRateHz = 96000,
      bitDepth = 24,
    )
    val mp3Track = flacTrack.copy(
      id = 2L,
      title = "Tema MP3",
      formatLabel = "MP3",
      filePath = "/storage/emulated/0/Music/tema.mp3",
      sampleRateHz = 44100,
      bitDepth = 16,
    )
    assertTrue(flacTrack.isHighResolution)
    assertFalse(mp3Track.isHighResolution)
  }
}
