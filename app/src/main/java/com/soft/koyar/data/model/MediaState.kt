package com.soft.koyar.data.model

import android.graphics.Bitmap

/**
 * Represents the current state of multimedia playback.
 */
data class MediaState(
    val isPlaying: Boolean = false,
    val trackTitle: String = "Spotify / System Player",
    val artist: String = "SYSTEM MEDIA",
    val albumArtBitmap: Bitmap? = null
)
