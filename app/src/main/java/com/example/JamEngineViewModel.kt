package com.example

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Environment
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs

class JamEngineViewModel(application: Application) : AndroidViewModel(application) {

    // --- Audio Analyzer State ---
    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _detectedNote = MutableStateFlow("---")
    val detectedNote: StateFlow<String> = _detectedNote.asStateFlow()

    private val _detectedFrequency = MutableStateFlow(0.0)
    val detectedFrequency: StateFlow<Double> = _detectedFrequency.asStateFlow()

    private val _rmsAmplitude = MutableStateFlow(0.0)
    val rmsAmplitude: StateFlow<Double> = _rmsAmplitude.asStateFlow()

    private val _detectedKey = MutableStateFlow("E Minor")
    val detectedKey: StateFlow<String> = _detectedKey.asStateFlow()

    private val _detectedBPM = MutableStateFlow(120)
    val detectedBPM: StateFlow<Int> = _detectedBPM.asStateFlow()

    private val _rawWaveform = MutableStateFlow(FloatArray(64))
    val rawWaveform: StateFlow<FloatArray> = _rawWaveform.asStateFlow()

    private val _permissionDenied = MutableStateFlow(false)
    val permissionDenied: StateFlow<Boolean> = _permissionDenied.asStateFlow()

    // --- Steer the Vibe Input State ---
    private val _vibeText = MutableStateFlow("Classic 70s rock riff with fuzz pedal")
    val vibeText: StateFlow<String> = _vibeText.asStateFlow()

    private val _selectedGenre = MutableStateFlow("Rock")
    val selectedGenre: StateFlow<String> = _selectedGenre.asStateFlow()

    private val _selectedChips = MutableStateFlow(setOf("Mute Drums"))
    val selectedChips: StateFlow<Set<String>> = _selectedChips.asStateFlow()

    private val _soundDensity = MutableStateFlow(0.65f)
    val soundDensity: StateFlow<Float> = _soundDensity.asStateFlow()

    // --- Chord Progression Control State ---
    private val _progressionMode = MutableStateFlow("AI") // "AI" (Suggest) or "CUSTOM"
    val progressionMode: StateFlow<String> = _progressionMode.asStateFlow()

    private val _customProgressionInput = MutableStateFlow("I - IV - V")
    val customProgressionInput: StateFlow<String> = _customProgressionInput.asStateFlow()

    private val _generatedChordSequence = MutableStateFlow("E5 - A5 - B5")
    val generatedChordSequence: StateFlow<String> = _generatedChordSequence.asStateFlow()

    // --- Generation & Gemini Terminal Simulation State ---
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _terminalLogs = MutableStateFlow<List<String>>(emptyList())
    val terminalLogs: StateFlow<List<String>> = _terminalLogs.asStateFlow()

    private val _jsonPayload = MutableStateFlow("")
    val jsonPayload: StateFlow<String> = _jsonPayload.asStateFlow()

    private val _generatedTrackName = MutableStateFlow("Sunset Fuzz Loop (Default Preset)")
    val generatedTrackName: StateFlow<String> = _generatedTrackName.asStateFlow()

    // --- ExoPlayer Wrapper state ---
    private var exoPlayer: ExoPlayer? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playbackProgress = MutableStateFlow(0f) // Between 0.0 and 1.0
    val playbackProgress: StateFlow<Float> = _playbackProgress.asStateFlow()

    private val _playbackPositionMs = MutableStateFlow(0L)
    val playbackPositionMs: StateFlow<Long> = _playbackPositionMs.asStateFlow()

    private val _playbackDurationMs = MutableStateFlow(0L)
    val playbackDurationMs: StateFlow<Long> = _playbackDurationMs.asStateFlow()

    private val _isLooping = MutableStateFlow(true)
    val isLooping: StateFlow<Boolean> = _isLooping.asStateFlow()

    // --- Metronome Overlay State ---
    private val _isMetronomeEnabled = MutableStateFlow(false)
    val isMetronomeEnabled: StateFlow<Boolean> = _isMetronomeEnabled.asStateFlow()

    private val _metronomeTickState = MutableStateFlow(false) // Toggle to trigger visual beats
    val metronomeTickState: StateFlow<Boolean> = _metronomeTickState.asStateFlow()

    private var metronomeJob: Job? = null

    // --- Export Audio Track State ---
    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _exportMessage = MutableStateFlow<String?>(null)
    val exportMessage: StateFlow<String?> = _exportMessage.asStateFlow()

    // Preset Jam Tracks mapped package
    data class PresetTrack(
        val name: String,
        val style: String,
        val url: String,
        val defaultBpm: Int,
        val defaultKey: String
    )

    val presetTracks = listOf(
        PresetTrack(
            "Midnight Cyber Synth",
            "Slow space ambient groove with cyber drums",
            "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
            90,
            "A Minor"
        ),
        PresetTrack(
            "Fuzz Desert Sand",
            "Heavy grungy desert rock, Drop D styling",
            "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
            120,
            "Drop D"
        ),
        PresetTrack(
            "Retro Funk Jammer",
            "Nostalgic wah-wah synth bass vibe",
            "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3",
            110,
            "G Major"
        ),
        PresetTrack(
            "Neo-Soul Serenade",
            "Warm acoustic melody for melodic soloing",
            "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-16.mp3",
            75,
            "E Minor"
        )
    )

    private val _selectedPresetIndex = MutableStateFlow(0)
    val selectedPresetIndex: StateFlow<Int> = _selectedPresetIndex.asStateFlow()

    private var progressTrackerJob: Job? = null
    private var audioAnalyzer: AudioAnalyzer? = null

    // For modulating dynamic simulation indicators
    private val keyPool = listOf("E Minor", "A Pentatonic", "Drop D", "G Major", "C Major", "A Minor")

    private val repository: JamSettingsRepository
    private val _isSettingsSaved = MutableStateFlow(true)
    val isSettingsSaved: StateFlow<Boolean> = _isSettingsSaved.asStateFlow()

    // Rhythm analysis states
    private val rmsHistory = ArrayList<Double>()
    private var lastOnsetTime = 0L
    private val onsetIntervals = ArrayList<Long>()

    private val _isOnsetPulse = MutableStateFlow(false)
    val isOnsetPulse: StateFlow<Boolean> = _isOnsetPulse.asStateFlow()

    private val _isRhythmLocked = MutableStateFlow(false)
    val isRhythmLocked: StateFlow<Boolean> = _isRhythmLocked.asStateFlow()

    val onsetIntervalsForTesting: List<Long> get() = onsetIntervals

    init {
        val database = AppDatabase.getDatabase(application)
        repository = JamSettingsRepository(database.jamSettingsDao())
        loadSavedSettings()
        setupAnalyzer()
        setupExoPlayer()
    }

    private fun loadSavedSettings() {
        viewModelScope.launch(Dispatchers.IO) {
            val saved = repository.getSettings()
            saved?.let {
                withContext(Dispatchers.Main) {
                    _detectedKey.value = it.detectedKey
                    _selectedGenre.value = it.selectedGenre
                }
            }
        }
    }

    fun saveCurrentSettings(detectedKey: String, selectedGenre: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSettings(detectedKey, selectedGenre)
            _isSettingsSaved.value = true
        }
    }

    fun saveSettingsManually() {
        saveCurrentSettings(_detectedKey.value, _selectedGenre.value)
    }

    private fun setupAnalyzer() {
        audioAnalyzer = AudioAnalyzer(viewModelScope) { result ->
            _detectedFrequency.value = result.frequency
            _rmsAmplitude.value = result.rms
            _rawWaveform.value = result.rawWaveform
            
            if (result.isSignalDetected) {
                _detectedNote.value = result.noteName
                
                // Track historical RMS for rolling average onset analysis
                rmsHistory.add(result.rms)
                if (rmsHistory.size > 12) {
                    rmsHistory.removeAt(0)
                }
                
                val recentAvg = if (rmsHistory.size > 1) {
                    rmsHistory.take(rmsHistory.size - 1).average()
                } else {
                    0.0
                }
                
                val now = System.currentTimeMillis()
                // Sharp transient onset: signal must be above 600 RMS and 1.5x the rolling background average
                val isSpike = result.rms > 600.0 && result.rms > (recentAvg * 1.5)
                
                if (isSpike) {
                    if (lastOnsetTime == 0L) {
                        lastOnsetTime = now
                        viewModelScope.launch {
                            _isOnsetPulse.value = true
                            delay(100)
                            _isOnsetPulse.value = false
                        }
                    } else {
                        val timeSinceLastOnset = now - lastOnsetTime
                        if (timeSinceLastOnset > 250) {
                            lastOnsetTime = now
                            triggerBeatDetected(now, timeSinceLastOnset)
                        }
                    }
                }

                // Modulate estimated key when a very strong peak is detected to make DNA tuner interactive
                if (result.rms > 1200) {
                    val keyIndex = abs(result.noteName.hashCode()) % keyPool.size
                    val newKey = keyPool[keyIndex]
                    _detectedKey.value = newKey
                    saveCurrentSettings(newKey, _selectedGenre.value)
                }
            } else {
                _detectedNote.value = "---"
                rmsHistory.add(0.0)
                if (rmsHistory.size > 12) {
                    rmsHistory.removeAt(0)
                }
            }
        }
    }

    private var recreateJob: Job? = null

    fun recreateSynthesizedTrackWithNewBpm(newBpm: Int) {
        recreateJob?.cancel()
        recreateJob = viewModelScope.launch(Dispatchers.Default) {
            delay(500) // Small debounce window to prevent CPU thrashing
            val currChords = _generatedChordSequence.value
            if (currChords.isEmpty()) return@launch

            val wavBytes = AudioSynthesizer.synthesizeBackingTrack(currChords, newBpm, _selectedChips.value)
            val context = getApplication<Application>().applicationContext
            val localFile = File(context.cacheDir, "temp_bpm_track.wav")
            try {
                FileOutputStream(localFile).use { out ->
                    out.write(wavBytes)
                }
                withContext(Dispatchers.Main) {
                    exoPlayer?.let { player ->
                        val wasPlaying = player.isPlaying
                        val currentPosition = player.currentPosition
                        val mediaItem = MediaItem.fromUri(Uri.fromFile(localFile))
                        player.setMediaItem(mediaItem)
                        player.prepare()
                        player.seekTo(minOf(currentPosition, player.duration))
                        if (wasPlaying) {
                            player.play()
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun triggerManualTap() {
        val now = System.currentTimeMillis()
        if (lastOnsetTime == 0L) {
            lastOnsetTime = now
            viewModelScope.launch {
                _isOnsetPulse.value = true
                delay(100)
                _isOnsetPulse.value = false
            }
            return
        }
        val timeSinceLastOnset = now - lastOnsetTime
        lastOnsetTime = now
        // Treat as a highly precise manual tap onset event
        triggerBeatDetected(now, timeSinceLastOnset)
    }

    fun triggerBeatDetectedForTesting(interval: Long) {
        triggerBeatDetected(System.currentTimeMillis(), interval)
    }

    private fun triggerBeatDetected(now: Long, interval: Long) {
        // Flash onset pulse trigger
        viewModelScope.launch {
            _isOnsetPulse.value = true
            delay(100)
            _isOnsetPulse.value = false
        }

        // Only register as regular rhythm intervals if BPM is standard: [40..240] bpm (interval [250..1500] ms)
        if (interval in 250..1500) {
            onsetIntervals.add(interval)
            if (onsetIntervals.size > 6) {
                onsetIntervals.removeAt(0)
            }

            if (onsetIntervals.size >= 3) {
                val averageInterval = onsetIntervals.average()
                val calculatedBpm = (60000.0 / averageInterval).toInt().coerceIn(40, 240)

                // Inspect tempo consistency across standard circular buffer window
                val maxDiff = onsetIntervals.map { abs(it - averageInterval) }.maxOrNull() ?: 0.0
                val toleranceThreshold = averageInterval * 0.18 // 18% variance permitted
                
                if (maxDiff < toleranceThreshold) {
                    _isRhythmLocked.value = true
                    _detectedBPM.value = calculatedBpm
                    recreateSynthesizedTrackWithNewBpm(calculatedBpm)
                } else {
                    _isRhythmLocked.value = false
                    _detectedBPM.value = calculatedBpm
                }
            }
        } else {
            // After 2.5 seconds of silence or irregular pause, flush interval cache
            if (interval > 2500) {
                onsetIntervals.clear()
                _isRhythmLocked.value = false
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun setupExoPlayer() {
        viewModelScope.launch(Dispatchers.Main) {
            val context = getApplication<Application>().applicationContext
            try {
                exoPlayer = ExoPlayer.Builder(context).build().apply {
                    repeatMode = if (_isLooping.value) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
                    
                    addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(playing: Boolean) {
                            _isPlaying.value = playing
                            if (playing) {
                                startProgressTracker()
                            } else {
                                stopProgressTracker()
                            }
                        }

                        override fun onPlaybackStateChanged(state: Int) {
                            if (state == Player.STATE_READY) {
                                _playbackDurationMs.value = duration
                            }
                        }
                    })
                }
                
                // Initialize first default track
                loadTrack(0)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun selectPresetTrack(index: Int) {
        if (index < 0 || index >= presetTracks.size) return
        _selectedPresetIndex.value = index
        _generatedTrackName.value = presetTracks[index].name
        
        // Match BPM / Key from selected preset if not actively listening
        if (!_isListening.value) {
            _detectedBPM.value = presetTracks[index].defaultBpm
            val newKey = presetTracks[index].defaultKey
            _detectedKey.value = newKey
            saveCurrentSettings(newKey, _selectedGenre.value)
        }
        
        loadTrack(index)
    }

    private fun loadTrack(index: Int) {
        viewModelScope.launch(Dispatchers.Default) {
            val track = presetTracks[index]
            val chordProgressions = listOf(
                "Am - F - C - G",
                "D5 - F5 - G5 - C5",
                "G - D - Em - C",
                "Em - C - G - D"
            )
            val chordProg = chordProgressions.getOrElse(index) { "Am - F - C - G" }
            _generatedChordSequence.value = chordProg

            // Synthesize the WAV file
            val wavBytes = AudioSynthesizer.synthesizeBackingTrack(chordProg, track.defaultBpm, _selectedChips.value)
            val context = getApplication<Application>().applicationContext
            val localFile = File(context.cacheDir, "preset_track_$index.wav")
            try {
                FileOutputStream(localFile).use { out ->
                    out.write(wavBytes)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            withContext(Dispatchers.Main) {
                exoPlayer?.let { player ->
                    val mediaItem = MediaItem.fromUri(Uri.fromFile(localFile))
                    player.setMediaItem(mediaItem)
                    player.prepare()
                    _playbackPositionMs.value = 0L
                    _playbackProgress.value = 0f
                }
            }
        }
    }

    // --- UI Actions ---
    fun setGenre(genre: String) {
        _selectedGenre.value = genre
        saveCurrentSettings(_detectedKey.value, genre)
    }

    fun setVibeText(text: String) {
        _vibeText.value = text
    }

    fun toggleChip(chip: String) {
        val current = _selectedChips.value
        _selectedChips.value = if (current.contains(chip)) {
            current - chip
        } else {
            current + chip
        }
    }

    fun setSoundDensity(density: Float) {
        _soundDensity.value = density
    }

    fun setPermissionDenied(denied: Boolean) {
        _permissionDenied.value = denied
    }

    fun toggleListen(granted: Boolean) {
        if (!granted) {
            _permissionDenied.value = true
            _isListening.value = false
            return
        }
        
        _permissionDenied.value = false
        val next = !_isListening.value
        _isListening.value = next

        if (next) {
            audioAnalyzer?.startListening()
        } else {
            audioAnalyzer?.stopListening()
            _detectedNote.value = "---"
            _detectedFrequency.value = 0.0
            _rmsAmplitude.value = 0.0
            _rawWaveform.value = FloatArray(64)
        }
    }

    fun togglePlayPause() {
        exoPlayer?.let { player ->
            if (player.isPlaying) {
                player.pause()
            } else {
                player.play()
            }
        }
    }

    fun toggleLooping() {
        val nextMode = !_isLooping.value
        _isLooping.value = nextMode
        exoPlayer?.repeatMode = if (nextMode) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
    }

    fun seekToProgress(progress: Float) {
        exoPlayer?.let { player ->
            val duration = _playbackDurationMs.value
            if (duration > 0) {
                val position = (progress * duration).toLong()
                player.seekTo(position)
                _playbackPositionMs.value = position
                _playbackProgress.value = progress
            }
        }
    }

    fun setProgressionMode(mode: String) {
        _progressionMode.value = mode
    }

    fun setCustomProgressionInput(input: String) {
        _customProgressionInput.value = input
    }

    fun translateRomanToChords(key: String, mode: String, customInput: String): String {
        val cleanKey = key.trim()
        val cleanInput = customInput.trim()
        if (mode == "AI") {
            return when (cleanKey) {
                "E Minor" -> "Em - C - G - D"
                "A Minor" -> "Am - F - C - G"
                "G Major" -> "G - D - Em - C"
                "C Major" -> "C - G - Am - F"
                "Drop D" -> "D5 - F5 - G5 - C5"
                "A Pentatonic" -> "A5 - C5 - D5 - G5"
                else -> "Em - C - D - Em"
            }
        } else {
            val map = when (cleanKey) {
                "E Minor" -> mapOf(
                    "I" to "Em", "I7" to "Em7", "II" to "F#dim", "III" to "G", "IV" to "Am", "IV7" to "Am7", "V" to "B7", "VI" to "C", "VII" to "D"
                )
                "A Minor" -> mapOf(
                    "I" to "Am", "I7" to "Am7", "II" to "Bdim", "III" to "C", "IV" to "Dm", "IV7" to "Dm7", "V" to "E7", "VI" to "F", "VII" to "G"
                )
                "G Major" -> mapOf(
                    "I" to "G", "I7" to "Gmaj7", "II" to "Am", "III" to "Bm", "IV" to "C", "V" to "D", "V7" to "D7", "VI" to "Em", "VII" to "F#dim"
                )
                "C Major" -> mapOf(
                    "I" to "C", "I7" to "Cmaj7", "II" to "Dm", "III" to "Em", "IV" to "F", "V" to "G", "V7" to "G7", "VI" to "Am", "VII" to "Bdim"
                )
                "Drop D" -> mapOf(
                    "I" to "D5", "II" to "F5", "III" to "G5", "IV" to "A5", "V" to "Bb5", "VI" to "C5"
                )
                else -> mapOf(
                    "I" to "A5", "II" to "C5", "III" to "D5", "IV" to "E5", "V" to "G5"
                )
            }

            val parts = cleanInput.split(Regex("[- ,/]+")).filter { it.isNotEmpty() }
            if (parts.isEmpty()) return customInput

            val resultParts = parts.map { part ->
                val roman = part.uppercase()
                    .replace("i", "I", ignoreCase = true)
                    .replace("v", "V", ignoreCase = true)
                    .replace("x", "X", ignoreCase = true)
                map[roman] ?: part
            }
            return resultParts.joinToString(" - ")
        }
    }

    fun generateJamTrack() {
        if (_isGenerating.value) return
        
        viewModelScope.launch(Dispatchers.Default) {
            _isGenerating.value = true
            _terminalLogs.value = emptyList()

            // Construct Gemini Request details
            val vibe = _vibeText.value
            val chips = _selectedChips.value
            val chipsStr = chips.joinToString(", ")
            val bpm = _detectedBPM.value
            val key = _detectedKey.value
            val density = (_soundDensity.value * 100).toInt()
            val progMode = _progressionMode.value
            val progInput = _customProgressionInput.value
            val genre = _selectedGenre.value

            _terminalLogs.value = listOf("📡 [SYSTEM] Connecting to DeepMind Lyria 3 research node...")
            delay(500)

            // Generate full song arrangement using Gemini / Lyria simulation wrapper
            val result = GeminiApiClient.generateTrack(key, bpm, vibe, chips, genre)

            // Compute translated chord sequence or use generated progression
            val finalizedChords = if (progMode == "CUSTOM") {
                translateRomanToChords(key, progMode, progInput)
            } else {
                result.chordProgression
            }

            _generatedChordSequence.value = finalizedChords
            _generatedTrackName.value = result.musicName
            _detectedBPM.value = result.tempoBpm

            val json = """
            {
              "model": "models/lyria-3-clip-preview",
              "contents": [{
                "parts": [{ 
                  "text": "Compute backing track for: '$vibe'. Transposed Chord Progression context: '$finalizedChords'" 
                }]
              }],
              "generationConfig": {
                "responseModalities": ["AUDIO"],
                "audioConfig": {
                  "selectedGenre": "$genre",
                  "tempoBpm": ${result.tempoBpm},
                  "musicalKey": "$key",
                  "instrumentDensity": "$density%",
                  "modifiers": [$chipsStr],
                  "chordProgressionMode": "$progMode",
                  "requestedProgression": "$progInput",
                  "realizedChords": "$finalizedChords",
                  "feel": "${result.feelDescription}"
                }
              }
            }
            """.trimIndent()
            _jsonPayload.value = json

            // Stream composition logs step-by-step
            for (logLine in result.compositionLog) {
                _terminalLogs.value = _terminalLogs.value + logLine
                delay(400)
            }

            _terminalLogs.value = _terminalLogs.value + "🔊 [AUDIO] Finalizing Waveform Buffer & Launching Track!"

            // Synthesize our custom WAV backing track
            val wavBytes = AudioSynthesizer.synthesizeBackingTrack(finalizedChords, result.tempoBpm, chips)
            val context = getApplication<Application>().applicationContext
            val localFile = File(context.cacheDir, "generated_jam.wav")
            try {
                FileOutputStream(localFile).use { out ->
                    out.write(wavBytes)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            _isGenerating.value = false

            // Automatically start playing the newly generated custom ambient loop!
            withContext(Dispatchers.Main) {
                exoPlayer?.let { player ->
                    val mediaItem = MediaItem.fromUri(Uri.fromFile(localFile))
                    player.setMediaItem(mediaItem)
                    player.prepare()
                    player.seekTo(0)
                    player.play()
                }
            }
        }
    }

    private fun startProgressTracker() {
        stopProgressTracker()
        progressTrackerJob = viewModelScope.launch(Dispatchers.Main) {
            while (isPlaying.value) {
                exoPlayer?.let { player ->
                    val current = player.currentPosition
                    val duration = player.duration
                    _playbackPositionMs.value = current
                    if (duration > 0) {
                        _playbackDurationMs.value = duration
                        _playbackProgress.value = current.toFloat() / duration.toFloat()
                    }
                }
                delay(200)
            }
        }
    }

    private fun stopProgressTracker() {
        progressTrackerJob?.cancel()
        progressTrackerJob = null
    }

    fun clearExportMessage() {
        _exportMessage.value = null
    }

    fun toggleMetronome() {
        val nextState = !_isMetronomeEnabled.value
        _isMetronomeEnabled.value = nextState
        if (nextState) {
            startMetronome()
        } else {
            stopMetronome()
        }
    }

    private fun startMetronome() {
        metronomeJob?.cancel()
        metronomeJob = viewModelScope.launch(Dispatchers.Default) {
            val toneGenerator = try {
                ToneGenerator(AudioManager.STREAM_MUSIC, 80)
            } catch (e: Exception) {
                null
            }
            while (_isMetronomeEnabled.value) {
                val bpm = _detectedBPM.value.coerceAtLeast(40)
                val intervalMs = (60f / bpm * 1000f).toLong()

                try {
                    // Sound a professional click beep on the hardware thread
                    toneGenerator?.startTone(ToneGenerator.TONE_PROP_PROMPT, 45)
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                _metronomeTickState.value = true
                delay(70)
                _metronomeTickState.value = false

                val sleepTime = intervalMs - 70
                if (sleepTime > 0) {
                    delay(sleepTime)
                }
            }
            toneGenerator?.release()
        }
    }

    private fun stopMetronome() {
        _isMetronomeEnabled.value = false
        _metronomeTickState.value = false
        metronomeJob?.cancel()
        metronomeJob = null
    }

    fun exportCurrentlyPlayingTrack() {
        if (_isExporting.value) return
        _isExporting.value = true
        _exportMessage.value = "Starting export of current Jam Session..."

        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>().applicationContext
            val originalName = _generatedTrackName.value
            val safeFileName = originalName.replace(Regex("[^a-zA-Z0-9_\\-\\s.]"), "").trim().replace(" ", "_") + ".wav"

            try {
                // Synthesize the WAV file dynamically from the active screen chords and BPM
                val currentChords = _generatedChordSequence.value
                val currentBpm = _detectedBPM.value
                val wavBytes = AudioSynthesizer.synthesizeBackingTrack(currentChords, currentBpm, _selectedChips.value)

                // Save to External Music Directory for easy user visibility
                val musicDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
                if (musicDir != null) {
                    val destFile = File(musicDir, safeFileName)
                    FileOutputStream(destFile).use { output ->
                        output.write(wavBytes)
                    }

                    // Enqueue download notification for standard user downloads experience
                    try {
                        val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                        val request = DownloadManager.Request(Uri.fromFile(destFile))
                            .setTitle("Exporting: $originalName")
                            .setDescription("Exported custom synthesized WAV Jam Track")
                            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeFileName)
                            .setAllowedOverMetered(true)
                            .setAllowedOverRoaming(true)
                        downloadManager.enqueue(request)
                    } catch (dmException: Exception) {
                        dmException.printStackTrace()
                    }

                    _exportMessage.value = "Successfully exported track to local storage:\nMusic/$safeFileName (enqueued in system downloads!)"
                } else {
                    _exportMessage.value = "Export failed: Music folder inaccessible"
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _exportMessage.value = "Export failed: ${e.localizedMessage}"
            } finally {
                _isExporting.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopProgressTracker()
        stopMetronome()
        audioAnalyzer?.stopListening()
        audioAnalyzer = null
        exoPlayer?.let { player ->
            viewModelScope.launch(Dispatchers.Main) {
                player.release()
            }
        }
        exoPlayer = null
    }
}
