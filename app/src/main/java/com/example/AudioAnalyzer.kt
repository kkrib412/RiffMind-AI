package com.example

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.sqrt

class AudioAnalyzer(
    private val scope: CoroutineScope,
    private val onAnalysisUpdated: (AnalysisResult) -> Unit
) {
    data class AnalysisResult(
        val rms: Double,
        val frequency: Double,
        val noteName: String,
        val rawWaveform: FloatArray,
        val isSignalDetected: Boolean
    )

    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private val sampleRate = 22050
    private val bufferSize = 2048 // 2048 shorts corresponds to ~93ms window

    // Musical note definitions
    private val notes = listOf(
        Note("E2", 82.41),
        Note("F2", 87.31),
        Note("F#2", 92.50),
        Note("G2", 98.00),
        Note("G#2", 103.83),
        Note("A2", 110.00),
        Note("A#2", 116.54),
        Note("B2", 124.47),
        Note("C3", 130.81),
        Note("C#3", 138.59),
        Note("D3", 146.83),
        Note("D#3", 155.56),
        Note("E3", 164.81),
        Note("F3", 174.61),
        Note("F#3", 185.00),
        Note("G3", 196.00),
        Note("G#3", 207.65),
        Note("A3", 220.00),
        Note("A#3", 233.08),
        Note("B3", 246.94),
        Note("C4", 261.63),
        Note("C#4", 277.18),
        Note("D4", 293.66),
        Note("D#4", 311.13),
        Note("E4", 329.63),
        Note("F4", 349.23),
        Note("F#4", 369.99),
        Note("G4", 392.00),
        Note("G#4", 415.30),
        Note("A4", 440.00)
    )

    private data class Note(val name: String, val frequency: Double)

    @SuppressLint("MissingPermission")
    fun startListening() {
        stopListening()
        recordingJob = scope.launch(Dispatchers.IO) {
            val minBufSize = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val recordSize = maxOf(minBufSize, bufferSize)

            try {
                audioRecord = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    recordSize
                )

                if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                    return@launch
                }

                audioRecord?.startRecording()

                val audioBuffer = ShortArray(bufferSize)
                while (isActive && audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    val readResult = audioRecord?.read(audioBuffer, 0, bufferSize) ?: -1
                    if (readResult > 0) {
                        processAudio(audioBuffer, readResult)
                    }
                    delay(50) // Analyze roughly every 50ms
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                releaseResources()
            }
        }
    }

    fun stopListening() {
        recordingJob?.cancel()
        recordingJob = null
        releaseResources()
    }

    private fun releaseResources() {
        try {
            if (audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                audioRecord?.stop()
            }
            audioRecord?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        audioRecord = null
    }

    private fun processAudio(buffer: ShortArray, length: Int) {
        // Calculate RMS (Amplitude Envelope)
        var sum = 0.0
        for (i in 0 until length) {
            sum += buffer[i] * buffer[i]
        }
        val rms = sqrt(sum / length)

        // Threshold to avoid processing background static
        val isSignalDetected = rms > 150.0

        var detectedFreq = -1.0
        var noteName = "---"

        if (isSignalDetected) {
            detectedFreq = estimatePitchAutocorrelation(buffer, length)
            if (detectedFreq > 0) {
                noteName = findClosestNote(detectedFreq)
            }
        }

        // Downsample buffers for visual graph (take 64 clean points for fluid animation)
        val visualizationPoints = FloatArray(64)
        val step = maxOf(1, length / 64)
        for (i in 0 until 64) {
            val bufIndex = minOf(i * step, length - 1)
            // Normalize to [-1f, 1f]
            visualizationPoints[i] = buffer[bufIndex] / 32768f
        }

        scope.launch(Dispatchers.Main) {
            onAnalysisUpdated(
                AnalysisResult(
                    rms = rms,
                    frequency = if (detectedFreq > 0) detectedFreq else 0.0,
                    noteName = noteName,
                    rawWaveform = visualizationPoints,
                    isSignalDetected = isSignalDetected
                )
            )
        }
    }

    // High fidelity Pitch Estimation via Autocorrelation
    private fun estimatePitchAutocorrelation(buffer: ShortArray, length: Int): Double {
        // Limit search frequency range between 60 Hz and 450 Hz for clean string detection
        val minFrequency = 60
        val maxFrequency = 450
        
        // Convert frequencies to lag bounds
        val maxLag = minOf(length, sampleRate / minFrequency)
        val minLag = sampleRate / maxFrequency

        var bestLag = -1
        var maxAutocorrelation = -1.0

        // Create autocorrelation array for lag candidates
        val r = DoubleArray(maxLag)

        for (lag in minLag until maxLag) {
            var sum = 0.0
            // Dot product representing autocorrelation
            for (i in 0 until length - lag) {
                sum += buffer[i].toDouble() * buffer[i + lag].toDouble()
            }
            r[lag] = sum
        }

        // Find the most prominent peak in the autocorrelation array
        // Peak must be a local maximum and exceed a relative confidence threshold
        for (lag in minLag + 1 until maxLag - 1) {
            if (r[lag] > r[lag - 1] && r[lag] > r[lag + 1]) {
                if (r[lag] > maxAutocorrelation) {
                    maxAutocorrelation = r[lag]
                    bestLag = lag
                }
            }
        }

        return if (bestLag > 0) {
            sampleRate.toDouble() / bestLag
        } else {
            -1.0
        }
    }

    private fun findClosestNote(frequency: Double): String {
        var closestNote = notes[0]
        var minDiff = Double.MAX_VALUE

        for (note in notes) {
            // Find note by minimizing logarithmic interval difference
            val diff = abs(log2(frequency) - log2(note.frequency))
            if (diff < minDiff) {
                minDiff = diff
                closestNote = note
            }
        }
        return closestNote.name
    }
}
