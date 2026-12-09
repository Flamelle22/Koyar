package com.soft.koyar.data.media

import android.media.audiofx.Visualizer
import android.util.Log
import kotlin.math.hypot

/**
 * Captures internal software system audio output via android.media.audiofx.Visualizer(0).
 * Analyzes FFT frequency bands (Bass, Mid, Treble) and outputs beat frame tokens
 * ('A', 'a', 'B', 'b', 'C', 'c') without using physical microphone APIs.
 */
class SystemAudioVisualizer(
    private val onBeatFrame: (String) -> Unit
) {
    companion object {
        private const val TAG = "SystemAudioVisualizer"
        private const val SYSTEM_AUDIO_SESSION = 0
    }

    private var visualizer: Visualizer? = null
    @Volatile
    private var isRunning = false

    private var bassEma = 0f
    private var midEma = 0f
    private var trebleEma = 0f

    @Synchronized
    fun start(): Boolean {
        if (isRunning) return true
        return try {
            val vis = Visualizer(SYSTEM_AUDIO_SESSION)
            if (vis.enabled) {
                vis.enabled = false
            }
            val range = Visualizer.getCaptureSizeRange()
            val captureSize = if (range != null && range.size >= 2) range[1] else 256
            vis.captureSize = captureSize

            val maxRate = Visualizer.getMaxCaptureRate()
            val status = vis.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(
                        visualizer: Visualizer?,
                        waveform: ByteArray?,
                        samplingRate: Int
                    ) {
                        // Software Internal Audio FFT capture only - no microphone waveform
                    }

                    override fun onFftDataCapture(
                        visualizer: Visualizer?,
                        fft: ByteArray?,
                        samplingRate: Int
                    ) {
                        if (fft != null && fft.isNotEmpty() && isRunning) {
                            processFft(fft)
                        }
                    }
                },
                maxRate,
                false, // waveform = false
                true   // fft = true
            )

            if (status == Visualizer.SUCCESS) {
                vis.enabled = true
                visualizer = vis
                isRunning = true
                Log.d(TAG, "Visualizer(0) successfully initialized on audio output session 0.")
                true
            } else {
                Log.e(TAG, "Visualizer.setDataCaptureListener returned error status: $status")
                vis.release()
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start Visualizer(0) system audio capture: ${e.message}", e)
            stop()
            false
        }
    }

    @Synchronized
    fun stop() {
        isRunning = false
        try {
            visualizer?.apply {
                if (enabled) {
                    enabled = false
                }
                release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping Visualizer: ${e.message}")
        } finally {
            visualizer = null
        }
    }

    fun isRunning(): Boolean = isRunning

    /**
     * Converts raw FFT byte array into Bass, Mid, and Treble energy levels,
     * mapped into beat frames ('A'/'a', 'B'/'b', 'C'/'c').
     */
    fun processFft(fft: ByteArray) {
        val n = fft.size
        if (n < 8) return

        val numBins = n / 2
        var bassSum = 0f
        var bassCount = 0
        var midSum = 0f
        var midCount = 0
        var trebleSum = 0f
        var trebleCount = 0

        for (k in 1 until numBins) {
            val real = fft[2 * k].toFloat()
            val imag = fft[2 * k + 1].toFloat()
            val mag = hypot(real, imag)

            when {
                k <= numBins / 8 -> {
                    bassSum += mag
                    bassCount++
                }
                k <= numBins / 3 -> {
                    midSum += mag
                    midCount++
                }
                else -> {
                    trebleSum += mag
                    trebleCount++
                }
            }
        }

        val bassAvg = if (bassCount > 0) bassSum / bassCount else 0f
        val midAvg = if (midCount > 0) midSum / midCount else 0f
        val trebleAvg = if (trebleCount > 0) trebleSum / trebleCount else 0f

        bassEma = 0.8f * bassEma + 0.2f * bassAvg
        midEma = 0.8f * midEma + 0.2f * midAvg
        trebleEma = 0.8f * trebleEma + 0.2f * trebleAvg

        val bassRatio = if (bassEma > 1f) bassAvg / bassEma else bassAvg
        val midRatio = if (midEma > 1f) midAvg / midEma else midAvg
        val trebleRatio = if (trebleEma > 1f) trebleAvg / trebleEma else trebleAvg

        val frame = when {
            bassRatio > 1.3f && bassAvg > 12f -> "A"
            bassRatio > 1.1f && bassAvg > 6f -> "a"
            midRatio > 1.3f && midAvg > 12f -> "B"
            midRatio > 1.1f && midAvg > 6f -> "b"
            trebleRatio > 1.3f && trebleAvg > 12f -> "C"
            trebleRatio > 1.1f && trebleAvg > 6f -> "c"
            bassAvg >= midAvg && bassAvg >= trebleAvg -> if (bassAvg > 8f) "A" else "a"
            midAvg >= trebleAvg -> if (midAvg > 8f) "B" else "b"
            else -> if (trebleAvg > 8f) "C" else "c"
        }

        onBeatFrame(frame)
    }
}
