package com.raincoatmouse.musicmind.core.player

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Lightweight procedural vinyl crackle synthesizer playing a subtle warm surface-noise
 * loop with occasional soft dust pops while the local vinyl player is active.
 */
class VinylCracklePlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var crackleJob: Job? = null

    fun setActive(active: Boolean) {
        if (active) start() else stop()
    }

    private fun start() {
        if (crackleJob?.isActive == true) return
        crackleJob =
            scope.launch {
                val sampleRate = 22_050
                val bufferSamples = 2_048
                val minBufBytes =
                    AudioTrack.getMinBufferSize(
                        sampleRate,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                    ).coerceAtLeast(bufferSamples * 2)

                val track =
                    runCatching {
                        AudioTrack
                            .Builder()
                            .setAudioAttributes(
                                AudioAttributes
                                    .Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                    .build(),
                            ).setAudioFormat(
                                AudioFormat
                                    .Builder()
                                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                    .setSampleRate(sampleRate)
                                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                    .build(),
                            ).setBufferSizeInBytes(minBufBytes)
                            .setTransferMode(AudioTrack.MODE_STREAM)
                            .build()
                    }.getOrNull() ?: return@launch

                val pcm = ShortArray(bufferSamples)
                val rng = Random(System.currentTimeMillis())
                var lastSample = 0f

                runCatching {
                    track.play()
                    while (isActive) {
                        for (i in pcm.indices) {
                            // Soft warm filtered hiss
                            val white = rng.nextFloat() * 2f - 1f
                            lastSample = lastSample * 0.88f + white * 0.12f
                            var sample = lastSample * 0.045f

                            // Occasional subtle dust tick/pop
                            if (rng.nextInt(1_600) == 0) {
                                sample += (rng.nextFloat() * 0.24f - 0.12f)
                            }
                            pcm[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
                        }
                        track.write(pcm, 0, pcm.size)
                    }
                }

                runCatching {
                    track.stop()
                    track.release()
                }
            }
    }

    fun stop() {
        crackleJob?.cancel()
        crackleJob = null
    }
}
