package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.model.SoundscapeTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

data class AmbientPlaybackState(
    val activeTrack: SoundscapeTrack = SoundscapeTrack.LOFI,
    val isPlaying: Boolean = false
)

class AmbientSoundPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playbackJob: Job? = null
    private var audioTrack: AudioTrack? = null

    private val _state = MutableStateFlow(AmbientPlaybackState())
    val state: StateFlow<AmbientPlaybackState> = _state.asStateFlow()

    fun togglePlayPause() {
        val current = _state.value
        if (current.isPlaying) {
            pause()
        } else {
            play(current.activeTrack)
        }
    }

    fun selectTrack(track: SoundscapeTrack, autoStart: Boolean = true) {
        val wasPlaying = _state.value.isPlaying
        _state.value = _state.value.copy(activeTrack = track)
        if (wasPlaying || autoStart) {
            play(track)
        }
    }

    fun play(track: SoundscapeTrack = _state.value.activeTrack) {
        stopAudioInternal()
        _state.value = AmbientPlaybackState(activeTrack = track, isPlaying = true)

        playbackJob = scope.launch {
            val sampleRate = 22050
            val minBufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val trackPlayer = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = trackPlayer
            try {
                trackPlayer.play()
                val buffer = ShortArray(2048)
                var brownState = 0.0
                var phase1 = 0.0
                var phase2 = 0.0
                var phase3 = 0.0
                var lfoPhase = 0.0
                val rng = Random(42)

                while (isActive) {
                    for (i in buffer.indices) {
                        val white = rng.nextDouble(-1.0, 1.0)
                        brownState = (brownState + 0.025 * white) / 1.025
                        lfoPhase += 2.0 * PI * 0.18 / sampleRate
                        val swell = 0.65 + 0.35 * sin(lfoPhase)

                        val sample = when (track) {
                            SoundscapeTrack.LOFI -> {
                                // Soft rain + warm Fmaj7/Cmaj7 lo-fi pad
                                phase1 += 2.0 * PI * 174.61 / sampleRate
                                phase2 += 2.0 * PI * 220.00 / sampleRate
                                phase3 += 2.0 * PI * 261.63 / sampleRate
                                val pad = (sin(phase1) + 0.7 * sin(phase2) + 0.6 * sin(phase3)) * 0.07 * swell
                                val rain = brownState * 0.45
                                pad + rain
                            }
                            SoundscapeTrack.ASMR -> {
                                // Gentle airy breath-like ocean whisper
                                val breath = 0.45 + 0.55 * sin(lfoPhase * 0.75)
                                brownState * 0.65 * breath + white * 0.015 * breath
                            }
                            SoundscapeTrack.FIRE -> {
                                // Warm hearth low rumble + subtle gentle ember crackle
                                val crackle = if (rng.nextDouble() < 0.0012) rng.nextDouble(-0.35, 0.35) else 0.0
                                brownState * 0.55 + crackle * 0.35
                            }
                        }
                        buffer[i] = (sample.coerceIn(-0.9, 0.9) * Short.MAX_VALUE * 0.45).toInt().toShort()
                    }
                    trackPlayer.write(buffer, 0, buffer.size)
                }
            } catch (_: Exception) {
                // Clean exit when stopped/released
            } finally {
                try {
                    trackPlayer.stop()
                    trackPlayer.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun pause() {
        stopAudioInternal()
        _state.value = _state.value.copy(isPlaying = false)
    }

    private fun stopAudioInternal() {
        playbackJob?.cancel()
        playbackJob = null
        audioTrack = null
    }

    fun release() {
        pause()
        scope.cancel()
    }
}
