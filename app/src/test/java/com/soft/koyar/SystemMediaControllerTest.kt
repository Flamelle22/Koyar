package com.soft.koyar

import com.soft.koyar.data.model.MediaState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SystemMediaControllerTest {

    @Test
    fun mediaState_initialFallbackState() {
        val state = MediaState()
        assertFalse(state.isPlaying)
        assertEquals("Spotify / System Player", state.trackTitle)
        assertEquals("SYSTEM MEDIA", state.artist)
        assertNull(state.albumArtBitmap)
    }

    @Test
    fun mediaState_customTrackState() {
        val customState = MediaState(
            isPlaying = true,
            trackTitle = "Cyberpunk Drive",
            artist = "Synthesizer",
            albumArtBitmap = null
        )
        assertEquals(true, customState.isPlaying)
        assertEquals("Cyberpunk Drive", customState.trackTitle)
        assertEquals("Synthesizer", customState.artist)
        assertNull(customState.albumArtBitmap)
    }
}
