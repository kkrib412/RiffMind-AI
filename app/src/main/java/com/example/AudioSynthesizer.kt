package com.example

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.IOException
import java.util.Random
import kotlin.math.cos
import kotlin.math.sin

object AudioSynthesizer {

    private const val SAMPLE_RATE = 22050 // High fidelity but low memory footprint

    fun getRootSemitone(root: String): Int {
        return when (root.uppercase().trim()) {
            "C" -> 0
            "C#" -> 1
            "DB" -> 1
            "D" -> 2
            "D#" -> 3
            "EB" -> 3
            "E" -> 4
            "F" -> 5
            "F#" -> 6
            "GB" -> 6
            "G" -> 7
            "G#" -> 8
            "AB" -> 8
            "A" -> 9
            "A#" -> 10
            "BB" -> 10
            "B" -> 11
            else -> 4 // Default to E
        }
    }

    private fun getChordOffsets(quality: String): List<Int> {
        val q = quality.lowercase().trim()
        return when {
            q.contains("dim") -> listOf(0, 3, 6)
            q.contains("m7") || q.contains("min7") -> listOf(0, 3, 7, 10)
            q.contains("maj7") -> listOf(0, 4, 7, 11)
            q.contains("7") || q.contains("dom7") -> listOf(0, 4, 7, 10)
            q.contains("m") || q.contains("min") -> listOf(0, 3, 7)
            q.contains("5") -> listOf(0, 7)
            else -> listOf(0, 4, 7) // Major
        }
    }

    private fun midiToFreq(midi: Int): Float {
        return (440.0 * Math.pow(2.0, (midi - 69) / 12.0)).toFloat()
    }

    fun synthesizeBackingTrack(chordProgressionStr: String, bpm: Int, selectedChips: Set<String> = emptySet()): ByteArray {
        val chords = chordProgressionStr.split(Regex("[-]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf("Em", "C", "G", "D") }

        // Timing parameters & dynamic modifiers
        val isDoubleTempo = selectedChips.contains("Double Tempo")
        val effectiveBpm = if (isDoubleTempo) bpm.coerceAtLeast(40) * 2 else bpm.coerceAtLeast(40)

        val beatsPerChord = 4
        val durationPerBeat = 60.0 / effectiveBpm.toDouble()
        val durationPerChord = beatsPerChord * durationPerBeat
        val totalDuration = chords.size * durationPerChord
        val numSamples = (totalDuration * SAMPLE_RATE).toInt()

        val sampleData = ShortArray(numSamples)
        val rand = Random()

        // Phase accumulators for anti-popping smooth synthesis
        var padPhase0 = 0.0
        var padPhase1 = 0.0
        var padPhase2 = 0.0
        var padPhase3 = 0.0
        var bassPhase = 0.0
        var kickPhase = 0.0

        val muteDrums = selectedChips.contains("Mute Drums")
        val muteBass = selectedChips.contains("Mute Bass")
        val onlyBassDrums = selectedChips.contains("Only Bass & Drums")
        val isAmbientSpace = selectedChips.contains("Ambient Space")

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE

            // 1. Identify active chord index
            val chordIdx = (t / durationPerChord).toInt().coerceIn(0, chords.lastIndex)
            val fullChordName = chords[chordIdx]

            // Extract root and quality
            var root = ""
            var quality = ""
            if (fullChordName.length >= 2 && (fullChordName[1] == '#' || fullChordName[1].lowercaseChar() == 'b')) {
                root = fullChordName.substring(0, 2)
                quality = fullChordName.substring(2)
            } else if (fullChordName.isNotEmpty()) {
                root = fullChordName.substring(0, 1)
                quality = fullChordName.substring(1)
            } else {
                root = "E"
                quality = "m"
            }

            val rootSemitone = getRootSemitone(root)
            val offsets = getChordOffsets(quality)

            // Setup chord frequencies (Pad octave 3)
            val padFreq0 = midiToFreq(rootSemitone + 48 + (offsets.getOrNull(0) ?: 0))
            val padFreq1 = midiToFreq(rootSemitone + 48 + (offsets.getOrNull(1) ?: 4))
            val padFreq2 = midiToFreq(rootSemitone + 48 + (offsets.getOrNull(2) ?: 7))
            val padFreq3 = if (offsets.size > 3) {
                midiToFreq(rootSemitone + 48 + offsets[3])
            } else {
                padFreq0 * 2f // octave double
            }

            // Setup bass frequency (octave 2)
            val bassFreq = midiToFreq(rootSemitone + 36)

            // Dynamic phase increment updates
            padPhase0 = (padPhase0 + 2.0 * Math.PI * padFreq0 / SAMPLE_RATE) % (2.0 * Math.PI)
            padPhase1 = (padPhase1 + 2.0 * Math.PI * padFreq1 / SAMPLE_RATE) % (2.0 * Math.PI)
            padPhase2 = (padPhase2 + 2.0 * Math.PI * padFreq2 / SAMPLE_RATE) % (2.0 * Math.PI)
            padPhase3 = (padPhase3 + 2.0 * Math.PI * padFreq3 / SAMPLE_RATE) % (2.0 * Math.PI)

            // A chord-level attack and release swell envelope
            val tInChord = t % durationPerChord
            val attackTime = if (isAmbientSpace) 1.2 else 0.4
            val decayTime = if (isAmbientSpace) 1.2 else 0.4
            
            val padEnvelope = if (tInChord < attackTime) {
                tInChord / attackTime // swell attack
            } else if (tInChord > durationPerChord - decayTime) {
                ((durationPerChord - tInChord) / decayTime).coerceAtLeast(0.0) // decay crossover
            } else {
                1.0
            }

            // Pad signal synthesizes a retro organ/string pad
            // Ambient Space adds a soft tremolo pulse filter effect for extra spacey flavor
            val tremolo = if (isAmbientSpace) 0.75 + 0.25 * sin(2.0 * Math.PI * 3.0 * t) else 1.0
            var padSample = if (!onlyBassDrums) {
                (sin(padPhase0) + sin(padPhase1) + sin(padPhase2) + sin(padPhase3) * 0.7) * 0.08 * padEnvelope * tremolo
            } else {
                0.0
            }

            // 2. Groovy Synth Bass: plays steady 8th notes
            val timeInBeat = t % durationPerBeat
            val eighthNoteIndex = ((t % durationPerBeat) / (durationPerBeat / 2.0)).toInt() // 0 or 1
            val bassPitch = if (eighthNoteIndex == 1) {
                // Play chord fifth as octave jump on syncopation!
                midiToFreq(rootSemitone + 36 + 7)
            } else {
                bassFreq
            }

            bassPhase = (bassPhase + 2.0 * Math.PI * bassPitch / SAMPLE_RATE) % (2.0 * Math.PI)
            
            // Bass envelope pluck
            val bassT = t % (durationPerBeat / 2.0)
            val bassDecay = if (isAmbientSpace) -6.0 else -12.0 // longer resonate bass in space
            val bassEnvelope = Math.exp(bassDecay * bassT) // pluck decay
            
            var bassSample = if (!muteBass) {
                sin(bassPhase) * 0.16 * bassEnvelope
            } else {
                0.0
            }

            // 3. Synth drum machine
            val beatIndex = (t / durationPerBeat).toInt()
            val measureBeatIndex = beatIndex % 4 // 1st, 2nd, 3rd, 4th beat of measure

            // A. Kick drum (Beats 1 & 3 of measure, measureBeatIndex 0 or 2)
            var kickSample = 0.0
            if (!muteDrums && (measureBeatIndex == 0 || measureBeatIndex == 2)) {
                if (timeInBeat < 0.12) {
                    val kickT = timeInBeat
                    // Rapid descending bass drop pitch slide
                    val kFreq = 35.0 + 80.0 * (1.0 - kickT / 0.12)
                    kickPhase = (kickPhase + 2.0 * Math.PI * kFreq / SAMPLE_RATE) % (2.0 * Math.PI)
                    val kEnv = Math.exp(-30.0 * kickT)
                    kickSample = sin(kickPhase) * 0.35 * kEnv
                }
            }

            // B. Snare drum (Beats 2 & 4 of measure, measureBeatIndex 1 or 3)
            var snareSample = 0.0
            if (!muteDrums && (measureBeatIndex == 1 || measureBeatIndex == 3)) {
                if (timeInBeat < 0.18) {
                    val snareT = timeInBeat
                    val sEnv = Math.exp(-18.0 * snareT)
                    // High frequency white noise burst
                    snareSample = (rand.nextDouble() * 2.0 - 1.0) * 0.18 * sEnv
                }
            }

            // C. Hi-hat cymbal (every eighth note)
            val eighthT = t % (durationPerBeat / 2.0)
            var hihatSample = 0.0
            if (!muteDrums && eighthT < 0.035) {
                val hEnv = Math.exp(-95.0 * eighthT)
                hihatSample = (rand.nextDouble() * 2.0 - 1.0) * 0.07 * hEnv
            }

            // Mix down
            val mixed = padSample + bassSample + kickSample + snareSample + hihatSample
            sampleData[i] = (mixed.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort()
        }

        // Pack ShortArray to a raw WAV ByteArray
        return writeWavHeader(sampleData)
    }

    private fun writeShortLE(out: DataOutputStream, value: Int) {
        out.writeByte(value and 0xFF)
        out.writeByte((value shr 8) and 0xFF)
    }

    private fun writeWavHeader(samples: ShortArray): ByteArray {
        val totalAudioLen = samples.size * 2
        val totalDataLen = totalAudioLen + 36
        val sampleRate = SAMPLE_RATE
        val channels = 1
        val byteRate = SAMPLE_RATE * 2 // 16 bit * 1 channel

        val out = ByteArrayOutputStream()
        val data = DataOutputStream(out)

        try {
            // "RIFF"
            data.writeBytes("RIFF")
            // File size - 8
            data.writeInt(Integer.reverseBytes(totalDataLen))
            // "WAVE"
            data.writeBytes("WAVE")
            // "fmt "
            data.writeBytes("fmt ")
            // Chunk size
            data.writeInt(Integer.reverseBytes(16))
            // Format (1 for PCM)
            writeShortLE(data, 1)
            // Channels (1)
            writeShortLE(data, channels)
            // Sample rate
            data.writeInt(Integer.reverseBytes(sampleRate))
            // Byte rate
            data.writeInt(Integer.reverseBytes(byteRate))
            // Block align
            writeShortLE(data, channels * 2)
            // Bits per sample (16)
            writeShortLE(data, 16)
            // "data"
            data.writeBytes("data")
            // Data chunk size
            data.writeInt(Integer.reverseBytes(totalAudioLen))

            // Write short samples as Little-Endian bytes
            for (sample in samples) {
                writeShortLE(data, sample.toInt())
            }

            data.flush()
        } catch (e: IOException) {
            e.printStackTrace()
        }

        return out.toByteArray()
    }
}
