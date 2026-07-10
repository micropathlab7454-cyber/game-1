package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.*
import kotlin.math.sin
import kotlin.random.Random

object AudioSynthManager {
    private const val TAG = "AudioSynth"
    private const val SAMPLE_RATE = 22050

    var sfxEnabled: Boolean = true
    var bgmEnabled: Boolean = true

    private var bgmJob: Job? = null
    private val synthScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    // Static sound effect buffers
    private var swingBuffer: ShortArray? = null
    private var hitBuffer: ShortArray? = null
    private var healBuffer: ShortArray? = null
    private var spellBuffer: ShortArray? = null
    private var levelUpBuffer: ShortArray? = null
    private var selectBuffer: ShortArray? = null

    init {
        // Pre-generate standard sound effects
        try {
            swingBuffer = generateSweep(440f, 110f, 0.15f, "sine")
            hitBuffer = generateNoise(0.12f)
            healBuffer = generateSweep(220f, 880f, 0.35f, "triangle")
            spellBuffer = generateSweep(600f, 1500f, 0.25f, "sawtooth")
            levelUpBuffer = generateArpeggio(shortArrayOf(261, 329, 392, 523), 0.1f)
            selectBuffer = generateSweep(800f, 1200f, 0.05f, "sine")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize sound buffers", e)
        }
    }

    // Play synthesized static buffer
    fun playSfx(type: String) {
        if (!sfxEnabled) return
        
        val buffer = when (type.lowercase()) {
            "swing" -> swingBuffer
            "hit" -> hitBuffer
            "heal" -> healBuffer
            "spell" -> spellBuffer
            "levelup" -> levelUpBuffer
            "select" -> selectBuffer
            else -> null
        } ?: return

        synthScope.launch {
            try {
                val size = buffer.size * 2
                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(size)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(buffer, 0, buffer.size)
                audioTrack.play()
                
                // Release tracker once finished
                val playDurationMs = (buffer.size.toFloat() / SAMPLE_RATE * 1000).toLong() + 100
                delay(playDurationMs)
                audioTrack.stop()
                audioTrack.release()
            } catch (e: Exception) {
                Log.e(TAG, "Sfx execution failed for $type", e)
            }
        }
    }

    // Start background music loop using streamed AudioTrack
    fun startBgm() {
        if (!bgmEnabled || bgmJob != null) return

        bgmJob = synthScope.launch {
            var bgmTrack: AudioTrack? = null
            try {
                val minBufferSize = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                
                bgmTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufferSize)
                    .build()

                bgmTrack.play()

                // A spooky gothic arpeggio melody looping in D-minor / A-major
                // Notes in Hz: D3 (146), F3 (174), A3 (220), D4 (293), E3 (165), G3 (196), A#3 (233), C#3 (138), E3 (165), A3 (220)
                val melody = arrayOf(
                    floatArrayOf(146.83f, 174.61f, 220.00f, 293.66f), // Dm
                    floatArrayOf(146.83f, 174.61f, 220.00f, 293.66f), // Dm
                    floatArrayOf(155.56f, 196.00f, 233.08f, 311.13f), // D# (Rift vibe)
                    floatArrayOf(138.59f, 164.81f, 220.00f, 277.18f)  // A Major
                )

                var chordIndex = 0
                val noteDuration = 0.25f // 250ms per note
                val numSamplesNote = (SAMPLE_RATE * noteDuration).toInt()
                val writeBuffer = ShortArray(numSamplesNote)

                while (isActive && bgmEnabled) {
                    val notes = melody[chordIndex]
                    for (noteFreq in notes) {
                        if (!isActive || !bgmEnabled) break
                        
                        // Generate a quiet triangle-like synth note
                        for (i in 0 until numSamplesNote) {
                            val time = i.toDouble() / SAMPLE_RATE
                            val rawValue = sin(2.0 * Math.PI * noteFreq * time)
                            // Soft sawtooth overlay for grittier dark fantasy feel
                            val rawSaw = 1.0 - 2.0 * ((time * noteFreq) % 1.0)
                            val combined = (rawValue * 0.7 + rawSaw * 0.3) * 0.12 // Keep it quiet in the background
                            
                            writeBuffer[i] = (combined * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        }
                        
                        bgmTrack.write(writeBuffer, 0, writeBuffer.size)
                        yield()
                    }
                    chordIndex = (chordIndex + 1) % melody.size
                }
            } catch (e: Exception) {
                Log.e(TAG, "Bgm streamed loop failed", e)
            } finally {
                try {
                    bgmTrack?.stop()
                    bgmTrack?.release()
                } catch (e: Exception) { /* Silent */ }
            }
        }
    }

    fun stopBgm() {
        bgmJob?.cancel()
        bgmJob = null
    }

    // --- SOUND WAVE GENERATION HELPER SUBROUTINES ---

    private fun generateSweep(startFreq: Float, endFreq: Float, durationSec: Float, waveType: String): ShortArray {
        val numSamples = (SAMPLE_RATE * durationSec).toInt()
        val buffer = ShortArray(numSamples)
        
        for (i in 0 until numSamples) {
            val progress = i.toFloat() / numSamples
            val currentFreq = startFreq + (endFreq - startFreq) * progress
            val time = i.toDouble() / SAMPLE_RATE
            
            val sampleValue = when (waveType.lowercase()) {
                "triangle" -> {
                    val cycle = (time * currentFreq) % 1.0
                    val v = if (cycle < 0.5) cycle * 2.0 else 2.0 - cycle * 2.0
                    -1.0 + 2.0 * v
                }
                "sawtooth" -> {
                    1.0 - 2.0 * ((time * currentFreq) % 1.0)
                }
                else -> { // "sine"
                    sin(2.0 * Math.PI * currentFreq * time)
                }
            }
            
            // Fade out at the end to prevent clicking pops
            val volumeEnvelope = if (progress > 0.8f) (1f - progress) / 0.2f else 1f
            val amplitude = sampleValue * 0.35 * volumeEnvelope
            
            buffer[i] = (amplitude * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    private fun generateNoise(durationSec: Float): ShortArray {
        val numSamples = (SAMPLE_RATE * durationSec).toInt()
        val buffer = ShortArray(numSamples)
        var lastVal = 0f
        
        for (i in 0 until numSamples) {
            val progress = i.toFloat() / numSamples
            // White noise combined with low pass filters for a "slash impact" crunched sound
            val noise = Random.nextFloat() * 2f - 1f
            lastVal = lastVal * 0.85f + noise * 0.15f
            
            // Fast envelope decay
            val envelope = (1f - progress) * (1f - progress)
            val amplitude = lastVal * 0.6f * envelope
            
            buffer[i] = (amplitude * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    private fun generateArpeggio(notes: ShortArray, noteDurationSec: Float): ShortArray {
        val totalSamples = (SAMPLE_RATE * noteDurationSec * notes.size).toInt()
        val buffer = ShortArray(totalSamples)
        val samplesPerNote = (SAMPLE_RATE * noteDurationSec).toInt()
        
        for (n in notes.indices) {
            val freq = notes[n].toFloat()
            for (i in 0 until samplesPerNote) {
                val index = n * samplesPerNote + i
                if (index >= totalSamples) break
                val time = i.toDouble() / SAMPLE_RATE
                val rawValue = sin(2.0 * Math.PI * freq * time)
                
                // Add minor third harmonics for gothic flavor
                val harmonics = sin(2.0 * Math.PI * freq * 1.5 * time) * 0.2
                
                // Decay note towards its end
                val noteProgress = i.toFloat() / samplesPerNote
                val envelope = 1f - noteProgress
                val amplitude = (rawValue + harmonics) * 0.3 * envelope
                
                buffer[index] = (amplitude * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return buffer
    }
}
