package com.soft.koyar.data.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import com.soft.koyar.data.model.MediaState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Real Android system media controller interfacing with active MediaSessions (e.g. Spotify, YouTube Music)
 * and dispatching media key events via AudioManager.
 */
class SystemMediaController(private val context: Context) {

    private val audioManager: AudioManager? = try {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    } catch (_: Exception) {
        null
    }

    private val mediaSessionManager: MediaSessionManager? = try {
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    } catch (_: Exception) {
        null
    }

    private val componentName = ComponentName(context, MediaNotificationListenerService::class.java)

    private val _mediaState = MutableStateFlow(
        MediaState(
            isPlaying = false,
            trackTitle = "Spotify / System Player",
            artist = "SYSTEM MEDIA",
            albumArtBitmap = null
        )
    )
    val mediaState: StateFlow<MediaState> = _mediaState.asStateFlow()

    private var activeController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            updateFromActiveController()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            updateFromActiveController()
        }

        override fun onSessionDestroyed() {
            updateActiveSessions()
        }
    }

    private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        attachToActiveController(controllers)
    }

    init {
        registerSessionListener()
    }

    fun isNotificationListenerGranted(): Boolean {
        return try {
            val pkgName = context.packageName
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            flat != null && flat.contains(pkgName)
        } catch (_: Exception) {
            false
        }
    }

    fun registerSessionListener() {
        try {
            val msm = mediaSessionManager ?: return setFallbackState()
            val controllers = msm.getActiveSessions(componentName)
            attachToActiveController(controllers)

            msm.addOnActiveSessionsChangedListener(
                sessionsChangedListener,
                componentName,
                Handler(Looper.getMainLooper())
            )
        } catch (_: SecurityException) {
            setFallbackState()
        } catch (_: Exception) {
            setFallbackState()
        }
    }

    fun unregisterSessionListener() {
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        } catch (_: Exception) {}
        try {
            activeController?.unregisterCallback(controllerCallback)
        } catch (_: Exception) {}
        activeController = null
    }

    private fun updateActiveSessions() {
        try {
            val msm = mediaSessionManager ?: return setFallbackState()
            val controllers = msm.getActiveSessions(componentName)
            attachToActiveController(controllers)
        } catch (_: Exception) {
            try {
                activeController?.unregisterCallback(controllerCallback)
            } catch (_: Exception) {}
            activeController = null
            setFallbackState()
        }
    }

    private fun attachToActiveController(controllers: List<MediaController>?) {
        try {
            activeController?.unregisterCallback(controllerCallback)
        } catch (_: Exception) {}

        val newController = controllers?.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers?.firstOrNull()

        activeController = newController
        try {
            newController?.registerCallback(controllerCallback, Handler(Looper.getMainLooper()))
        } catch (_: Exception) {}

        updateFromActiveController()
    }

    private fun updateFromActiveController() {
        val controller = activeController
        if (controller == null) {
            setFallbackState()
            return
        }

        val metadata = controller.metadata
        val playbackState = controller.playbackState

        val isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getText(MediaMetadata.METADATA_KEY_TITLE)?.toString()
            ?: "Spotify / System Player"

        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: controller.packageName ?: "SYSTEM MEDIA"

        val artBitmap: Bitmap? = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)

        _mediaState.value = MediaState(
            isPlaying = isPlaying,
            trackTitle = title,
            artist = artist,
            albumArtBitmap = artBitmap
        )
    }

    private fun setFallbackState() {
        _mediaState.value = MediaState(
            isPlaying = false,
            trackTitle = "Spotify / System Player",
            artist = "SYSTEM MEDIA",
            albumArtBitmap = null
        )
    }

    /**
     * Dispatches KEYCODE_MEDIA_NEXT (DOWN + UP) via AudioManager.
     */
    fun skipNext() {
        dispatchKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    /**
     * Dispatches KEYCODE_MEDIA_PREVIOUS (DOWN + UP) via AudioManager.
     */
    fun skipPrevious() {
        dispatchKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    /**
     * Dispatches KEYCODE_MEDIA_PLAY_PAUSE (DOWN + UP) via AudioManager.
     */
    fun togglePlayPause() {
        dispatchKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    private fun dispatchKeyEvent(keyCode: Int) {
        val am = audioManager ?: return
        val eventDown = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
        val eventUp = KeyEvent(KeyEvent.ACTION_UP, keyCode)
        am.dispatchMediaKeyEvent(eventDown)
        am.dispatchMediaKeyEvent(eventUp)
    }
}
