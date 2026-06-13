package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Audio DNA & Jam Engine", appName)
  }

  @Test
  fun `verify initial genre and setGenre in JamEngineViewModel`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = JamEngineViewModel(app)
    
    // Initial genre should be "Rock"
    assertEquals("Rock", viewModel.selectedGenre.value)
    
    // Set genre to "Jazz" 
    viewModel.setGenre("Jazz")
    assertEquals("Jazz", viewModel.selectedGenre.value)
  }

  @Test
  fun `verify GeminiApiClient generateSimulation with Jazz and Electronic`() {
    val jazzResponse = GeminiApiClient.generateSimulation(
      key = "C Major",
      bpm = 100,
      vibeText = "smooth licks",
      chips = emptySet(),
      genre = "Jazz"
    )
    
    // Check that Jazz selected the matching chords and feel description
    assertEquals("Cmaj7 - Am7 - Dm7 - G7", jazzResponse.chordProgression)
    assertTrue(jazzResponse.feelDescription.contains("warm vintage lounge"))
    
    val elecResponse = GeminiApiClient.generateSimulation(
      key = "A Minor",
      bpm = 130,
      vibeText = "pumping beats",
      chips = emptySet(),
      genre = "Electronic"
    )
    
    assertEquals("Fm - Db - Ab - Eb", elecResponse.chordProgression)
    assertTrue(elecResponse.feelDescription.contains("pulsating acid square lfos"))
  }

  @Test
  fun `verify Room database write and read of settings`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    val dao = db.jamSettingsDao()
    val repo = JamSettingsRepository(dao)

    // Save initial settings
    repo.saveSettings(detectedKey = "G Major", selectedGenre = "Jazz")

    val loaded = repo.getSettings()
    assertNotNull(loaded)
    assertEquals("G Major", loaded?.detectedKey)
    assertEquals("Jazz", loaded?.selectedGenre)

    val flowVal = repo.settingsFlow.first()
    assertNotNull(flowVal)
    assertEquals("G Major", flowVal?.detectedKey)
    db.close()
  }

  @Test
  fun `verify rhythm analysis onset and manual tap tempo syncing`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = JamEngineViewModel(app)

    // Send 4 consistent intervals of 500ms (representing exactly 120 BPM)
    viewModel.triggerBeatDetectedForTesting(500)
    viewModel.triggerBeatDetectedForTesting(500)
    viewModel.triggerBeatDetectedForTesting(500)
    viewModel.triggerBeatDetectedForTesting(500)

    // Since we have played consistently across many beats, rhythm is locked and synced to 120 BPM!
    assertTrue(viewModel.isRhythmLocked.value)
    assertEquals(120, viewModel.detectedBPM.value)
  }
}
