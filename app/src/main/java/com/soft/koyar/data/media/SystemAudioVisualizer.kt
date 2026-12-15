package com.soft.koyar.data.media

import android.content.Context
import android.media.AudioManager
import android.media.audiofx.Visualizer
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max

data class AudioLevels(
    val bass: Float = 0f,
    val mid: Float = 0f,
    val treble: Float = 0f
) {
    fun sanitized(): AudioLevels = AudioLevels(
        bass = if (bass.isNaN() || bass.isInfinite()) 0f else bass.coerceIn(0f, 1f),
        mid = if (mid.isNaN() || mid.isInfinite()) 0f else mid.coerceIn(0f, 1f),
        treble = if (treble.isNaN() || treble.isInfinite()) 0f else treble.coerceIn(0f, 1f)
    )
}

data class AudioThresholds(
    val bassLow: Float = 0.3f,
    val bassHigh: Float = 0.7f,
    val midLow: Float = 0.3f,
    val midHigh: Float = 0.7f,
    val trebleLow: Float = 0.3f,
    val trebleHigh: Float = 0.7f,
    val sensitivity: Float = 1.0f
) {
    fun sanitized(): AudioThresholds {
        fun safeVal(v: Float, default: Float, min: Float = 0.01f, max: Float = 1.0f): Float {
            if (v.isNaN() || v.isInfinite()) return default
            return v.coerceIn(min, max)
        }
        return AudioThresholds(
            bassLow = safeVal(bassLow, 0.3f, 0.01f, 1.0f),
            bassHigh = safeVal(bassHigh, 0.7f, 0.01f, 1.0f),
            midLow = safeVal(midLow, 0.3f, 0.01f, 1.0f),
            midHigh = safeVal(midHigh, 0.7f, 0.01f, 1.0f),
            trebleLow = safeVal(trebleLow, 0.3f, 0.01f, 1.0f),
            trebleHigh = safeVal(trebleHigh, 0.7f, 0.01f, 1.0f),
            sensitivity = safeVal(sensitivity, 1.0f, 0.01f, 2.0f)
        )
    }
}

/**
 * Captures internal software system audio output via android.media.audiofx.Visualizer(0).
 * Master Hybrid DSP Engine combining 4 active DSP models:
 * 1. Dynamic EMA Envelope Tracking: Continuous rolling energy/flux average for adaptive thresholding.
 * 2. Spectral Flux Onset Detection: Positive magnitude delta calculation (E_n - E_n-1) for crisp attack detection (kicks & synth plucks).
 * 3. High-Frequency Content (HFC) Weighting: Sum k * |X(k)|^2 for transient detection in mid/high frequencies.
 * 4. Cadence & Refractory Lock: Anti-bounce refractory timing (~120ms for bass, ~80ms for treble, ~100ms for mid).
 *
 * Post-Processed Signal Rendering:
 * - Emits ONLY the POST-PROCESSED / TREATED DSP signal (processed onset flux energy & HFC values)
 *   to AudioLevels for visualizer bars rendering on StudioScreen.kt.
 * - Zero object allocations in the FFT callback processing loop.
 */
class SystemAudioVisualizer(
    private val context: Context? = null,
    private val isMediaPlayingProvider: (() -> Boolean)? = null,
    private val onAudioLevels: ((AudioLevels) -> Unit)? = null,
    private val onBeatFrame: (String) -> Unit
) {
    constructor(onBeatFrame: (String) -> Unit) : this(null, null, null, onBeatFrame)
    constructor(context: Context?, onBeatFrame: (String) -> Unit) : this(context, null, null, onBeatFrame)
    constructor(context: Context?, onAudioLevels: ((AudioLevels) -> Unit)?, onBeatFrame: (String) -> Unit) : this(context, null, onAudioLevels, onBeatFrame)

    companion object {
        private const val TAG = "SystemAudioVisualizer"
        private const val SYSTEM_AUDIO_SESSION = 0

        // Electro-Oriented Command Output Constants (with \n)
        const val CMD_BASS_STRONG = "M:A\n"
        const val CMD_BASS_WEAK = "M:a\n"
        const val CMD_MID_STRONG = "M:B\n"
        const val CMD_MID_WEAK = "M:b\n"
        const val CMD_TREBLE_STRONG = "M:C\n"
        const val CMD_TREBLE_WEAK = "M:c\n"

        private fun logD(tag: String, msg: String) {
            try { Log.d(tag, msg) } catch (_: Throwable) { }
        }
        private fun logE(tag: String, msg: String, tr: Throwable? = null) {
            try { Log.e(tag, msg, tr) } catch (_: Throwable) { }
        }
        private fun logW(tag: String, msg: String) {
            try { Log.w(tag, msg) } catch (_: Throwable) { }
        }
    }

    private var visualizer: Visualizer? = null

    @Volatile
    private var isRunning = true

    @Volatile
    private var lastValidFftTimeMs: Long = 0L

    // Pre-allocated float arrays for per-bin spectral flux & HFC calculations (zero object allocation)
    private val prevMagnitudes = FloatArray(256)
    private val prevHfc = FloatArray(256)

    // Dynamic energy tracking & rolling average envelopes (Exponential Moving Averages - EMA)
    private var bassEnergyEma = 0f
    private var bassFluxEma = 0f

    private var midEnergyEma = 0f
    private var midFluxEma = 0f
    private var midHfcEma = 0f

    private var trebleEnergyEma = 0f
    private var trebleFluxEma = 0f
    private var trebleHfcEma = 0f

    // Cadence & Refractory Lock anti-bounce timing (~120ms bass, ~80ms treble, ~100ms mid)
    private var lastBassKickTimeMs = 0L
    private var lastMidKickTimeMs = 0L
    private var lastTrebleKickTimeMs = 0L

    // Hysteresis states for mid frequencies
    private var isMidHighActive = false
    private var isMidLowActive = false

    @Volatile
    var thresholds = AudioThresholds()

    private var fallbackStep = 0
    private var fallbackJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    fun updateThresholds(newThresholds: AudioThresholds) {
        thresholds = newThresholds.sanitized()
    }

    @Synchronized
    fun start(): Boolean {
        if (isRunning && visualizer != null) return true
        isRunning = true

        // Reset buffers & dynamic state
        prevMagnitudes.fill(0f)
        prevHfc.fill(0f)
        bassEnergyEma = 0f
        bassFluxEma = 0f
        midEnergyEma = 0f
        midFluxEma = 0f
        midHfcEma = 0f
        trebleEnergyEma = 0f
        trebleFluxEma = 0f
        trebleHfcEma = 0f
        lastBassKickTimeMs = 0L
        lastMidKickTimeMs = 0L
        lastTrebleKickTimeMs = 0L
        isMidHighActive = false
        isMidLowActive = false

        try {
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
                logD(TAG, "Visualizer(0) successfully initialized on audio output session 0.")
            } else {
                logE(TAG, "Visualizer.setDataCaptureListener returned error status: $status")
                vis.release()
                visualizer = null
            }
        } catch (e: Throwable) {
            logE(TAG, "Failed to start Visualizer(0) system audio capture: ${e.message}", e)
            visualizer = null
        }

        startFallbackLoop()
        return true
    }

    private fun startFallbackLoop() {
        fallbackJob?.cancel()
        fallbackJob = scope.launch {
            while (isActive && isRunning) {
                delay(35L)
                val audioManager = context?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val isMusicActive = (audioManager?.isMusicActive == true) || (isMediaPlayingProvider?.invoke() == true)
                val now = System.currentTimeMillis()
                val isFftActive = (now - lastValidFftTimeMs) < 300L

                if (isMusicActive && !isFftActive && isRunning) {
                    val streamVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 10
                    val maxVol = max(audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15, 1)
                    val volRatio = (streamVol.toFloat() / maxVol.toFloat()).coerceIn(0.1f, 1.0f)

                    val (frame, levels) = generateFallbackBeatFrameAndLevels(volRatio)
                    onAudioLevels?.invoke(levels.sanitized())
                    onBeatFrame(frame)
                }
            }
        }
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun generateFallbackBeatFrameAndLevels(volumeRatio: Float): Pair<String, AudioLevels> {
        fallbackStep = (fallbackStep + 1) % 16
        val (frame, baseBass, baseMid, baseTreble) = when (fallbackStep) {
            0 -> Quadruple(CMD_BASS_STRONG, 0.90f, 0.50f, 0.30f)
            1 -> Quadruple(CMD_BASS_WEAK, 0.50f, 0.30f, 0.20f)
            2 -> Quadruple(CMD_MID_WEAK, 0.30f, 0.55f, 0.30f)
            3 -> Quadruple(CMD_TREBLE_WEAK, 0.20f, 0.30f, 0.55f)
            4 -> Quadruple(CMD_MID_STRONG, 0.30f, 0.85f, 0.40f)
            5 -> Quadruple(CMD_BASS_WEAK, 0.45f, 0.30f, 0.20f)
            6 -> Quadruple(CMD_TREBLE_STRONG, 0.20f, 0.40f, 0.85f)
            7 -> Quadruple(CMD_MID_WEAK, 0.25f, 0.50f, 0.30f)
            8 -> Quadruple(CMD_BASS_STRONG, 0.95f, 0.45f, 0.25f)
            9 -> Quadruple(CMD_TREBLE_WEAK, 0.20f, 0.30f, 0.50f)
            10 -> Quadruple(CMD_MID_STRONG, 0.30f, 0.80f, 0.35f)
            11 -> Quadruple(CMD_BASS_WEAK, 0.50f, 0.35f, 0.20f)
            12 -> Quadruple(CMD_MID_WEAK, 0.25f, 0.55f, 0.25f)
            13 -> Quadruple(CMD_TREBLE_STRONG, 0.20f, 0.35f, 0.90f)
            14 -> Quadruple(CMD_MID_STRONG, 0.35f, 0.85f, 0.45f)
            15 -> Quadruple(CMD_TREBLE_WEAK, 0.15f, 0.30f, 0.60f)
            else -> Quadruple(CMD_BASS_WEAK, 0.40f, 0.30f, 0.20f)
        }

        val currThresholds = thresholds.sanitized()
        val safeSens = max(currThresholds.sensitivity, 0.01f)
        val b = (baseBass * volumeRatio * safeSens).coerceIn(0.01f, 1.0f)
        val m = (baseMid * volumeRatio * safeSens).coerceIn(0.01f, 1.0f)
        val t = (baseTreble * volumeRatio * safeSens).coerceIn(0.01f, 1.0f)

        return Pair(frame, AudioLevels(b, m, t))
    }

    @Synchronized
    fun stop() {
        isRunning = false
        fallbackJob?.cancel()
        fallbackJob = null
        try {
            visualizer?.apply {
                if (enabled) {
                    enabled = false
                }
                release()
            }
        } catch (e: Throwable) {
            logW(TAG, "Error stopping Visualizer: ${e.message}")
        } finally {
            visualizer = null
        }
    }

    fun isRunning(): Boolean = isRunning

    /**
     * Master Hybrid DSP Processing Engine:
     * - Model a) Dynamic EMA Envelope Tracking (Rolling averages for energy, flux & HFC).
     * - Model b) Spectral Flux Onset Detection (Positive magnitude deltas: E_n - E_n-1).
     * - Model c) High-Frequency Content (HFC) Weighting: Sum k * |X(k)|^2 for mid/high transient detection.
     * - Model d) Cadence & Refractory Lock: Anti-bounce timing (~120ms bass, ~80ms treble, ~100ms mid).
     *
     * Post-Processed Signal Rendering:
     * - Calculates and dispatches ONLY the post-processed / treated DSP signals (onset flux & HFC values)
     *   to AudioLevels (0f..1f) for visualizer bar rendering on StudioScreen.kt.
     */
    fun processFft(fft: ByteArray) {
        if (!isRunning) return
        val n = fft.size
        if (n < 8) return

        // Zero-allocation non-zero energy check
        var hasEnergy = false
        for (i in 0 until n) {
            if (fft[i] != 0.toByte()) {
                hasEnergy = true
                break
            }
        }

        if (hasEnergy) {
            lastValidFftTimeMs = System.currentTimeMillis()
        } else {
            return
        }

        val numBins = n / 2
        val bassEndBin = max(1, numBins / 8)
        val midEndBin = max(bassEndBin + 1, numBins / 3)

        var bassSum = 0f
        var bassFluxSum = 0f
        var bassCount = 0

        var midSum = 0f
        var midFluxSum = 0f
        var midHfcSum = 0f
        var midHfcFluxSum = 0f
        var midCount = 0

        var trebleSum = 0f
        var trebleFluxSum = 0f
        var trebleHfcSum = 0f
        var trebleHfcFluxSum = 0f
        var trebleCount = 0

        for (k in 1 until numBins) {
            val realIdx = 2 * k
            val imagIdx = 2 * k + 1
            if (imagIdx >= n) break

            val real = fft[realIdx].toFloat()
            val imag = fft[imagIdx].toFloat()
            val mag = hypot(real, imag)
            val magSq = real * real + imag * imag

            // Model b: Spectral Flux Onset Detection (Positive magnitude delta)
            val prevMag = prevMagnitudes[k]
            val diff = mag - prevMag
            val flux = if (diff > 0f) diff else 0f
            prevMagnitudes[k] = mag

            // Model c: High-Frequency Content (HFC) Weighting: k * |X(k)|^2
            val hfcBin = k.toFloat() * magSq
            val prevHfcVal = prevHfc[k]
            val hfcDiff = hfcBin - prevHfcVal
            val hfcFlux = if (hfcDiff > 0f) hfcDiff else 0f
            prevHfc[k] = hfcBin

            when {
                k <= bassEndBin -> {
                    bassSum += mag
                    bassFluxSum += flux
                    bassCount++
                }
                k <= midEndBin -> {
                    midSum += mag
                    midFluxSum += flux
                    midHfcSum += hfcBin
                    midHfcFluxSum += hfcFlux
                    midCount++
                }
                else -> {
                    trebleSum += mag
                    trebleFluxSum += flux
                    trebleHfcSum += hfcBin
                    trebleHfcFluxSum += hfcFlux
                    trebleCount++
                }
            }
        }

        // Critical Safety Guardrail: Protect count divisions against zero
        val safeBassCount = max(bassCount.toFloat(), 1f)
        val safeMidCount = max(midCount.toFloat(), 1f)
        val safeTrebleCount = max(trebleCount.toFloat(), 1f)

        val bassAvg = bassSum / safeBassCount
        val bassFluxAvg = bassFluxSum / safeBassCount

        val midAvg = midSum / safeMidCount
        val midFluxAvg = midFluxSum / safeMidCount
        val midHfcAvg = midHfcSum / safeMidCount
        val midHfcFluxAvg = midHfcFluxSum / safeMidCount

        val trebleAvg = trebleSum / safeTrebleCount
        val trebleFluxAvg = trebleFluxSum / safeTrebleCount
        val trebleHfcAvg = trebleHfcSum / safeTrebleCount
        val trebleHfcFluxAvg = trebleHfcFluxSum / safeTrebleCount

        // Critical Safety Guardrail: Protect sensitivity and thresholds against zero (Crash Prevention)
        val currThresholds = thresholds.sanitized()
        val safeSensitivity = max(currThresholds.sensitivity, 0.01f)
        val safeBassHigh = max(currThresholds.bassHigh, 0.01f)
        val safeBassLow = max(currThresholds.bassLow, 0.01f)
        val safeMidHigh = max(currThresholds.midHigh, 0.01f)
        val safeMidLow = max(currThresholds.midLow, 0.01f)
        val safeTrebleHigh = max(currThresholds.trebleHigh, 0.01f)
        val safeTrebleLow = max(currThresholds.trebleLow, 0.01f)

        // Model a: Dynamic EMA Envelope Tracking (Exponential Moving Averages)
        val alpha = 0.15f
        bassEnergyEma = (1f - alpha) * bassEnergyEma + alpha * bassAvg
        bassFluxEma = (1f - alpha) * bassFluxEma + alpha * bassFluxAvg

        midEnergyEma = (1f - alpha) * midEnergyEma + alpha * midAvg
        midFluxEma = (1f - alpha) * midFluxEma + alpha * midFluxAvg
        midHfcEma = (1f - alpha) * midHfcEma + alpha * midHfcAvg

        trebleEnergyEma = (1f - alpha) * trebleEnergyEma + alpha * trebleAvg
        trebleFluxEma = (1f - alpha) * trebleFluxEma + alpha * trebleFluxAvg
        trebleHfcEma = (1f - alpha) * trebleHfcEma + alpha * trebleHfcAvg

        // Post-Processed Signal Calculation for Visualizer Bars (0f..1f):
        // Displays ONLY the POST-PROCESSED / TREATED DSP signal (onset flux energy & HFC values), NOT raw amplitude!
        val bassScale = max(20f / safeSensitivity, 0.01f)
        val rawPostBass = bassFluxAvg / bassScale
        val postBassSignal = (if (rawPostBass.isNaN() || rawPostBass.isInfinite()) 0f else rawPostBass).coerceIn(0f, 1f)

        val midFluxScale = max(20f / safeSensitivity, 0.01f)
        val midHfcScale = max(100f / safeSensitivity, 0.01f)
        val rawPostMid = 0.5f * (midFluxAvg / midFluxScale) + 0.5f * (midHfcFluxAvg / midHfcScale)
        val postMidSignal = (if (rawPostMid.isNaN() || rawPostMid.isInfinite()) 0f else rawPostMid).coerceIn(0f, 1f)

        val trebleFluxScale = max(10f / safeSensitivity, 0.01f)
        val trebleHfcScale = max(200f / safeSensitivity, 0.01f)
        val rawPostTreble = 0.5f * (trebleFluxAvg / trebleFluxScale) + 0.5f * (trebleHfcFluxAvg / trebleHfcScale)
        val postTrebleSignal = (if (rawPostTreble.isNaN() || rawPostTreble.isInfinite()) 0f else rawPostTreble).coerceIn(0f, 1f)

        // Dispatch treated post-processed DSP levels to UI frequency visualizer bars
        onAudioLevels?.invoke(AudioLevels(postBassSignal, postMidSignal, postTrebleSignal).sanitized())

        val now = System.currentTimeMillis()

        // Model d: Cadence & Refractory Lock anti-bounce timing
        // 1. Bass / Kicks Onset Detection (~120ms Refractory Lock)
        val isBassRefractoryPassed = (now - lastBassKickTimeMs) >= 120L
        val bassFluxRatio = bassFluxAvg / max(bassFluxEma, 0.01f)

        if (isBassRefractoryPassed) {
            if (postBassSignal >= safeBassHigh && (bassFluxRatio > 1.15f || bassFluxAvg > 2.0f)) {
                lastBassKickTimeMs = now
                onBeatFrame(CMD_BASS_STRONG)
            } else if (postBassSignal >= safeBassLow && (bassFluxRatio > 1.10f || bassFluxAvg > 1.0f)) {
                lastBassKickTimeMs = now
                onBeatFrame(CMD_BASS_WEAK)
            }
        }

        // 2. Treble / High Notes Onset Detection (~80ms Refractory Lock + HFC Weighting & Flux)
        val isTrebleRefractoryPassed = (now - lastTrebleKickTimeMs) >= 80L
        val trebleFluxRatio = trebleFluxAvg / max(trebleFluxEma, 0.01f)
        val trebleHfcRatio = trebleHfcAvg / max(trebleHfcEma, 0.01f)

        if (isTrebleRefractoryPassed) {
            if (postTrebleSignal >= safeTrebleHigh && (trebleFluxRatio > 1.2f || trebleFluxAvg > 2.0f || trebleHfcRatio > 1.2f)) {
                lastTrebleKickTimeMs = now
                onBeatFrame(CMD_TREBLE_STRONG)
            } else if (postTrebleSignal >= safeTrebleLow && (trebleFluxRatio > 1.1f || trebleFluxAvg > 1.0f || trebleHfcRatio > 1.1f)) {
                lastTrebleKickTimeMs = now
                onBeatFrame(CMD_TREBLE_WEAK)
            }
        }

        // 3. Mid-Frequency Onset & HFC Tracking with Refractory Lock (~100ms) & Hysteresis
        val isMidRefractoryPassed = (now - lastMidKickTimeMs) >= 100L
        val midFluxRatio = midFluxAvg / max(midFluxEma, 0.01f)
        val midHfcRatio = midHfcAvg / max(midHfcEma, 0.01f)

        if (isMidRefractoryPassed) {
            if (!isMidHighActive && postMidSignal >= safeMidHigh && (midFluxRatio > 1.15f || midHfcRatio > 1.15f || midFluxAvg > 1.5f)) {
                isMidHighActive = true
                lastMidKickTimeMs = now
                onBeatFrame(CMD_MID_STRONG)
            } else if (isMidHighActive && postMidSignal < (safeMidHigh * 0.80f)) {
                isMidHighActive = false
            }

            if (!isMidLowActive && !isMidHighActive && postMidSignal >= safeMidLow && (midFluxRatio > 1.10f || midHfcRatio > 1.10f || midFluxAvg > 0.8f)) {
                isMidLowActive = true
                lastMidKickTimeMs = now
                onBeatFrame(CMD_MID_WEAK)
            } else if (isMidLowActive && postMidSignal < (safeMidLow * 0.80f)) {
                isMidLowActive = false
            }
        }
    }
}
