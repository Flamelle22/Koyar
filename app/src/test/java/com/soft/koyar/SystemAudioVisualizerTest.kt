package com.soft.koyar

import com.soft.koyar.data.media.AudioLevels
import com.soft.koyar.data.media.AudioThresholds
import com.soft.koyar.data.media.InternalAudioVisualizer
import com.soft.koyar.data.media.SystemAudioVisualizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemAudioVisualizerTest {

    private val validCommands = listOf("M:A\n", "M:a\n", "M:B\n", "M:b\n", "M:C\n", "M:c\n")

    @Test
    fun processFft_generatesValidBeatFrame() {
        var lastFrame: String? = null
        val visualizer = SystemAudioVisualizer { frame ->
            lastFrame = frame
        }

        // Create synthetic FFT array (256 bytes) with high Bass energy
        val syntheticFft = ByteArray(256)
        syntheticFft[4] = 80
        syntheticFft[5] = 60

        visualizer.processFft(syntheticFft)

        assertNotNull(lastFrame)
        assertTrue("Frame must be one of M:A\\n, M:a\\n, M:B\\n, M:b\\n, M:C\\n, M:c\\n", validCommands.contains(lastFrame))
    }

    @Test
    fun processFft_bassMidTrebleVariations() {
        val frames = mutableListOf<String>()
        val visualizer = SystemAudioVisualizer { frame ->
            frames.add(frame)
        }

        // Synthetic Bass peak
        val bassFft = ByteArray(256)
        bassFft[2] = 100
        bassFft[3] = 50
        visualizer.processFft(bassFft)

        // Synthetic Mid peak
        val midFft = ByteArray(256)
        midFft[40] = 100
        midFft[41] = 50
        visualizer.processFft(midFft)

        // Synthetic Treble peak
        val trebleFft = ByteArray(256)
        trebleFft[200] = 100
        trebleFft[201] = 50
        visualizer.processFft(trebleFft)

        assertTrue(frames.isNotEmpty())
        for (f in frames) {
            assertTrue("Frame $f must be one of electro M:...\\n commands", validCommands.contains(f))
        }
    }

    @Test
    fun processFft_silentFftData_doesNotEmitBeatFrame() {
        var emittedFrame: String? = null
        val visualizer = SystemAudioVisualizer { frame ->
            emittedFrame = frame
        }

        // All zero FFT array (silent)
        val silentFft = ByteArray(256)
        visualizer.processFft(silentFft)

        assertNull("Silent FFT (all zero bytes) should not directly trigger FFT beat frame", emittedFrame)
    }

    @Test
    fun internalAudioVisualizerTypealias_instantiatesCorrectly() {
        var frameReceived: String? = null
        val vis: InternalAudioVisualizer = InternalAudioVisualizer { frame ->
            frameReceived = frame
        }

        val bassFft = ByteArray(256)
        bassFft[2] = 100
        bassFft[3] = 50
        vis.processFft(bassFft)

        assertNotNull(frameReceived)
        assertTrue(validCommands.contains(frameReceived))
    }

    @Test
    fun dualThresholds_risingEdgeTriggersBeatCommands() {
        val frames = mutableListOf<String>()
        var reportedLevels: AudioLevels? = null

        val visualizer = SystemAudioVisualizer(
            context = null,
            onAudioLevels = { levels -> reportedLevels = levels },
            onBeatFrame = { frame -> frames.add(frame) }
        )

        visualizer.updateThresholds(
            AudioThresholds(
                bassLow = 0.2f,
                bassHigh = 0.6f,
                midLow = 0.2f,
                midHigh = 0.6f,
                trebleLow = 0.2f,
                trebleHigh = 0.6f
            )
        )

        // Frame 1: Low bass energy
        val lowBassFft = ByteArray(256)
        lowBassFft[4] = 80
        visualizer.processFft(lowBassFft)

        assertNotNull(reportedLevels)
        assertTrue("Weak beat 'M:a\\n' or strong beat 'M:A\\n' should be triggered on rising edge", frames.contains("M:a\n") || frames.contains("M:A\n"))

        frames.clear()

        // Wait for refractory period (~120ms) to pass for kick detection
        Thread.sleep(130L)

        // Frame 2: High bass energy
        val highBassFft = ByteArray(256)
        highBassFft[4] = 120
        highBassFft[5] = 120
        highBassFft[2] = 120
        highBassFft[3] = 120
        visualizer.processFft(highBassFft)

        assertTrue("Strong beat 'M:A\\n' should be triggered on rising edge above high threshold after refractory period", frames.contains("M:A\n"))

        frames.clear()

        // Frame 3: Falling edge - energy decreases back down to low energy (mag < prevMag)
        visualizer.processFft(lowBassFft)
        assertFalse("Falling edge (level going down) must NOT trigger strong beat 'M:A\\n'", frames.contains("M:A\n"))
    }

    @Test
    fun zeroSensitivity_doesNotCrash() {
        var levelsEmitted: AudioLevels? = null
        val visualizer = SystemAudioVisualizer(
            context = null,
            onAudioLevels = { lvl -> levelsEmitted = lvl },
            onBeatFrame = { _ -> }
        )

        // Set sensitivity to 0.0f and all thresholds to 0.0f
        val zeroThresholds = AudioThresholds(
            bassLow = 0f,
            bassHigh = 0f,
            midLow = 0f,
            midHigh = 0f,
            trebleLow = 0f,
            trebleHigh = 0f,
            sensitivity = 0f
        )
        visualizer.updateThresholds(zeroThresholds)

        val sanitized = zeroThresholds.sanitized()
        assertTrue("Sensitivity must be clamped >= 0.01f", sanitized.sensitivity >= 0.01f)
        assertTrue("BassLow must be clamped >= 0.01f", sanitized.bassLow >= 0.01f)

        val syntheticFft = ByteArray(256)
        syntheticFft[4] = 100
        syntheticFft[5] = 100

        // Must run without ArithmeticException or IndexOutOfBoundsException
        visualizer.processFft(syntheticFft)

        assertNotNull(levelsEmitted)
        val safeLvl = levelsEmitted!!
        assertFalse("Emitted levels must not be NaN", safeLvl.bass.isNaN())
        assertFalse("Emitted levels must not be Infinite", safeLvl.bass.isInfinite())
    }

    @Test
    fun spectralFlux_sustainedNote_suppressesImpulses() {
        val frames = mutableListOf<String>()
        val visualizer = SystemAudioVisualizer { frame ->
            frames.add(frame)
        }

        // Sharp transient (kick attack)
        val kickFft = ByteArray(256)
        kickFft[4] = 120
        kickFft[5] = 120
        visualizer.processFft(kickFft)
        val initialCount = frames.size

        // Sustained note: identical FFT frames fed repeatedly
        repeat(5) {
            visualizer.processFft(kickFft)
        }

        // Spectral flux for constant magnitude becomes zero, suppressing continuous impulse spamming
        val additionalFrames = frames.size - initialCount
        assertTrue("Sustained note must suppress or severely restrict continuous impulse spam", additionalFrames <= 1)
    }

    @Test
    fun postProcessedSignal_displaysTreatedFluxAndHfc_notRawAmplitude() {
        var lastLevels: AudioLevels? = null
        val visualizer = SystemAudioVisualizer(
            context = null,
            onAudioLevels = { lvl -> lastLevels = lvl },
            onBeatFrame = { _ -> }
        )

        val transientFft = ByteArray(256)
        transientFft[4] = 100
        transientFft[5] = 100

        // First frame: initial attack transient (delta > 0)
        visualizer.processFft(transientFft)
        val initialBassLevel = lastLevels?.bass ?: 0f
        assertTrue("Initial attack transient must produce non-zero post-processed bass signal", initialBassLevel > 0f)

        // Second frame: identical sustained note (delta == 0)
        visualizer.processFft(transientFft)
        val sustainedBassLevel = lastLevels?.bass ?: 0f
        assertEquals("Sustained note (zero positive delta) must result in 0 post-processed onset flux level", 0f, sustainedBassLevel, 0.001f)
    }

    @Test
    fun refractoryLock_preventsImmediateReTriggeringWithinRefractoryWindow() {
        val frames = mutableListOf<String>()
        val visualizer = SystemAudioVisualizer { frame ->
            frames.add(frame)
        }

        // Kick 1
        val kick1 = ByteArray(256)
        kick1[4] = 100
        kick1[5] = 100
        visualizer.processFft(kick1)
        val countAfterFirst = frames.size

        // Immediate Kick 2 without waiting 120ms (prevMag reset with lower value then spike)
        val dip = ByteArray(256)
        dip[4] = 10
        dip[5] = 10
        visualizer.processFft(dip)

        val kick2 = ByteArray(256)
        kick2[4] = 120
        kick2[5] = 120
        visualizer.processFft(kick2) // Within 120ms refractory lock!

        val bassFramesInRefractory = frames.subList(countAfterFirst, frames.size).filter { it == "M:A\n" || it == "M:a\n" }
        assertTrue("Bass kicks within 120ms refractory window must be locked out", bassFramesInRefractory.isEmpty())
    }

    @Test
    fun fallbackEngine_whenMediaPlaying_dispatchesBeatFrames() {
        val frames = mutableListOf<String>()
        var lastLevels: AudioLevels? = null

        val visualizer = SystemAudioVisualizer(
            context = null,
            isMediaPlayingProvider = { true },
            onAudioLevels = { lvl -> lastLevels = lvl },
            onBeatFrame = { frame -> frames.add(frame) }
        )

        visualizer.start()
        // Allow fallback engine coroutine loop to run for ~120ms
        Thread.sleep(150L)
        visualizer.stop()

        assertTrue("Fallback engine should generate beat frames when media is playing", frames.isNotEmpty())
        for (f in frames) {
            assertTrue("Beat frame must end with newline", f.endsWith("\n"))
            assertTrue("Beat frame must be one of valid electro beat commands", validCommands.contains(f))
        }
        assertNotNull("Fallback engine should report audio levels", lastLevels)
        assertFalse("Levels must not be NaN", lastLevels!!.bass.isNaN())
    }
}
