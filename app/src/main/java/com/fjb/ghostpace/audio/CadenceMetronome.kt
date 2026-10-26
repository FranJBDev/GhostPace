package com.fjb.ghostpace.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * High-precision cadence generator that produces rhythmic acoustic beats (clicks/pulses)
 * to lock the runner's foot strike into the target cadence (e.g., 170-180 SPM).
 */
class CadenceMetronome {

    private var audioTrack: AudioTrack? = null
    private var isPlaying = false
    private var job: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    private val sampleRate = 44100
    private val highClickPcm: ShortArray = generateClickWave(sampleRate, 880f, 0.045f) // high tone for accented beat
    private val normalClickPcm: ShortArray = generateClickWave(sampleRate, 660f, 0.035f) // regular cadence pulse

    private fun generateClickWave(rate: Int, frequency: Float, durationSec: Float): ShortArray {
        val numSamples = (rate * durationSec).toInt()
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val time = i.toFloat() / rate
            // Envelope: exponential decay for a crisp percussion feel
            val envelope = (1f - (i.toFloat() / numSamples)) * 0.9f
            val sample = (sin(2.0 * Math.PI * frequency * time) * envelope * Short.MAX_VALUE).toInt()
            buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    @Synchronized
    fun start(bpm: Int) {
        stop()
        isPlaying = true

        val minBufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        audioTrack = AudioTrack.Builder()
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
            .setBufferSizeInBytes(minBufferSize.coerceAtLeast(4096))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack?.play()

        job = scope.launch {
            var beatCounter = 0
            while (isActive && isPlaying) {
                val intervalMs = (60_000.0 / bpm.coerceIn(120, 220)).toLong()
                val wave = if (beatCounter % 4 == 0) highClickPcm else normalClickPcm
                audioTrack?.write(wave, 0, wave.size)
                beatCounter++
                delay(intervalMs.coerceAtLeast(200))
            }
        }
    }

    @Synchronized
    fun stop() {
        isPlaying = false
        job?.cancel()
        job = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        audioTrack = null
    }

    fun isRunning(): Boolean = isPlaying
}
