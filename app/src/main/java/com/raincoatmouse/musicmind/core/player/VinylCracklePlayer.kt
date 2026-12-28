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
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural vinyl crackle synthesizer playing a subtle needle-drop thump
 * when playback starts, a warm continuous surface-noise loop with soft dust pops while
 * playing, and a gentle needle-lift fade-out when paused or stopped.
 */
class VinylCracklePlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var crackleJob: Job? = null
    private var fadeOutJob: Job? = null

    fun setActive(active: Boolean) {
        if (active) start() else stop()
    }

    private fun start() {
        if (crackleJob?.isActive == true) return
        fadeOutJob?.cancel()
        crackleJob =
            scope.launch {
                val sampleRate = 22_050
                val bufferSamples = 2_048
                val track = buildAudioTrack(sampleRate, bufferSamples) ?: return@launch

                val rng = Random(System.currentTimeMillis())
                var lastSample = 0f

                runCatching {
                    track.play()

                    // Soft needle-drop intro (~220ms): low thump + brief vinyl lead-in hiss swell
                    val dropSamples = (sampleRate * 0.22f).toInt()
                    val dropPcm = ShortArray(dropSamples)
                    for (i in 0 until dropSamples) {
                        val t = i.toFloat() / sampleRate
                        val thump = sin(2.0 * PI * 68.0 * t).toFloat() * exp(-t * 22f) * 0.16f
                        val tick = if (i in 80..110) (rng.nextFloat() * 0.14f - 0.07f) else 0f
                        val white = rng.nextFloat() * 2f - 1f
                        lastSample = lastSample * 0.86f + white * 0.14f
                        val swell = (t / 0.22f).coerceIn(0f, 1f) * lastSample * 0.045f
                        val s = (thump + tick + swell).coerceIn(-1f, 1f)
                        dropPcm[i] = (s * Short.MAX_VALUE).toInt().toShort()
                    }
                    track.write(dropPcm, 0, dropPcm.size)

                    // Continuous warm vinyl surface hiss + occasional soft dust pops
                    val pcm = ShortArray(bufferSamples)
                    while (isActive) {
                        for (i in pcm.indices) {
                            val white = rng.nextFloat() * 2f - 1f
                            lastSample = lastSample * 0.88f + white * 0.12f
                            var sample = lastSample * 0.024f

                            if (rng.nextInt(2_400) == 0) {
                                sample += (rng.nextFloat() * 0.13f - 0.065f)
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
        val wasRunning = crackleJob?.isActive == true
        crackleJob?.cancel()
        crackleJob = null
        if (!wasRunning) return

        // Brief needle-lift outro (~160ms): quick soft click + decaying vinyl hiss
        fadeOutJob?.cancel()
        fadeOutJob =
            scope.launch {
                val sampleRate = 22_050
                val liftSamples = (sampleRate * 0.16f).toInt()
                val track = buildAudioTrack(sampleRate, liftSamples) ?: return@launch
                val rng = Random(System.currentTimeMillis())
                val pcm = ShortArray(liftSamples)
                var lastSample = 0f

                for (i in 0 until liftSamples) {
                    val t = i.toFloat() / sampleRate
                    val env = exp(-t * 18f)
                    val liftTick = if (i in 40..65) (rng.nextFloat() * 0.12f - 0.06f) else 0f
                    val liftThump = sin(2.0 * PI * 92.0 * t).toFloat() * exp(-t * 32f) * 0.10f
                    val white = rng.nextFloat() * 2f - 1f
                    lastSample = lastSample * 0.86f + white * 0.14f
                    val s = (liftThump + liftTick + lastSample * 0.04f * env).coerceIn(-1f, 1f)
                    pcm[i] = (s * Short.MAX_VALUE).toInt().toShort()
                }

                runCatching {
                    track.play()
                    track.write(pcm, 0, pcm.size)
                    track.stop()
                    track.release()
                }
            }
    }

    private fun buildAudioTrack(
        sampleRate: Int,
        bufferSamples: Int,
    ): AudioTrack? {
        val minBufBytes =
            AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(bufferSamples * 2)

        return runCatching {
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
        }.getOrNull()
    }
}
