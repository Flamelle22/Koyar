package com.soft.koyar

import com.soft.koyar.data.model.MediaState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaStateTest {

    @Test
    fun defaultMediaState_values() {
        val mediaState = MediaState()
        assertFalse(mediaState.isPlaying)
        assertEquals("Spotify / System Player", mediaState.trackTitle)
        assertEquals("SYSTEM MEDIA", mediaState.artist)
        assertNull(mediaState.albumArtBitmap)
    }

    @Test
    fun mediaState_copyAndToggle() {
        val initial = MediaState(isPlaying = true, trackTitle = "MIDNIGHT RIDER", artist = "CYBER CYCLES")
        val paused = initial.copy(isPlaying = false)
        assertFalse(paused.isPlaying)
        assertEquals("MIDNIGHT RIDER", paused.trackTitle)

        val nextTrack = paused.copy(isPlaying = true, trackTitle = "NEON HIGHWAY", artist = "SYNTHWAVE PRO")
        assertTrue(nextTrack.isPlaying)
        assertEquals("NEON HIGHWAY", nextTrack.trackTitle)
        assertEquals("SYNTHWAVE PRO", nextTrack.artist)
    }
}
