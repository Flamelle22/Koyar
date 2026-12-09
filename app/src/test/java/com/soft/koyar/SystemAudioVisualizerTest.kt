package com.soft.koyar

import com.soft.koyar.data.media.SystemAudioVisualizer
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemAudioVisualizerTest {

    @Test
    fun processFft_generatesValidBeatFrame() {
        var lastFrame: String? = null
        val visualizer = SystemAudioVisualizer { frame ->
            lastFrame = frame
        }

        // Create synthetic FFT array (256 bytes) with high Bass energy
        val syntheticFft = ByteArray(256)
        // Set bin 2 & 3 (Bass frequency) real & imaginary values
        syntheticFft[4] = 80
        syntheticFft[5] = 60

        visualizer.processFft(syntheticFft)

        assertNotNull(lastFrame)
        assertTrue(listOf("A", "a", "B", "b", "C", "c").contains(lastFrame))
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
            assertTrue("Frame $f must be one of A, a, B, b, C, c", listOf("A", "a", "B", "b", "C", "c").contains(f))
        }
    }
}
