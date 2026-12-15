package com.soft.koyar.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.soft.koyar.data.local.SettingsRepository
import com.soft.koyar.data.media.AudioLevels
import com.soft.koyar.data.media.AudioThresholds
import com.soft.koyar.data.media.SystemAudioVisualizer
import com.soft.koyar.data.media.SystemMediaController
import com.soft.koyar.data.model.BikeState
import com.soft.koyar.data.model.BluetoothDeviceInfo
import com.soft.koyar.data.model.ConnectionState
import com.soft.koyar.data.model.LaunchpadButton
import com.soft.koyar.data.model.LogMessage
import com.soft.koyar.data.model.MediaState
import com.soft.koyar.data.model.Preset
import com.soft.koyar.data.repository.BikeRepository
import com.soft.koyar.ui.theme.AppTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Main ViewModel exposing bike telemetry, connection status, log terminal entries,
 * preset configurations, custom command rebindings, global theme state, launchpad configuration,
 * emergency contacts and background monitoring.
 */
class MainViewModel(
    application: Application,
    private val bikeRepository: BikeRepository,
    private val systemMediaController: SystemMediaController = SystemMediaController(application)
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        bikeRepository = BikeRepository(application),
        systemMediaController = SystemMediaController(application)
    )

    val connectionState: StateFlow<ConnectionState> = bikeRepository.connectionState
    val bikeState: StateFlow<BikeState> = bikeRepository.bikeState
    val logs: StateFlow<List<LogMessage>> = bikeRepository.logs
    val discoveredDevices: StateFlow<List<BluetoothDeviceInfo>> = bikeRepository.discoveredDevices
    val isScanning: StateFlow<Boolean> = bikeRepository.isScanning

    val macAddress: StateFlow<String> = bikeRepository.macAddressFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val autoConnect: StateFlow<Boolean> = bikeRepository.autoConnectFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val appTheme: StateFlow<AppTheme> = bikeRepository.appThemeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppTheme.DARK_SMOKED
    )

    val uiStyle: StateFlow<String> = bikeRepository.uiStyleFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "MODERN"
    )

    val accentColor: StateFlow<String> = bikeRepository.accentColorFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "#00FF66"
    )

    val emergencyContact1: StateFlow<String> = bikeRepository.emergencyContact1Flow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "112"
    )

    val emergencyContact2: StateFlow<String> = bikeRepository.emergencyContact2Flow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "15"
    )

    val emergencyContact3: StateFlow<String> = bikeRepository.emergencyContact3Flow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "18"
    )

    val autoCallTimerSeconds: StateFlow<Int> = bikeRepository.autoCallTimerSecondsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 5
    )

    val autoCallPaused: StateFlow<Boolean> = bikeRepository.autoCallPausedFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val impactSensitivity: StateFlow<Float> = bikeRepository.impactSensitivityFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 50f
    )

    val launchpadButtons: StateFlow<List<LaunchpadButton>> = bikeRepository.launchpadButtonsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsRepository.getDefaultLaunchpadButtons()
    )

    val presets: StateFlow<List<Preset>> = bikeRepository.presetsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsRepository.DEFAULT_PRESETS
    )

    val commandMappings: StateFlow<Map<String, String>> = bikeRepository.commandMappingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsRepository.DEFAULT_COMMAND_MAPPINGS
    )

    val mediaState: StateFlow<MediaState> = systemMediaController.mediaState

    // Music Reactivity Mode State (System Audio Session 0 Visualizer)
    private val _isMusicReactivityActive = MutableStateFlow(false)
    val isMusicReactivityActive: StateFlow<Boolean> = _isMusicReactivityActive.asStateFlow()
    private var systemAudioVisualizer: SystemAudioVisualizer? = null

    private val _audioLevels = MutableStateFlow(AudioLevels())
    val audioLevels: StateFlow<AudioLevels> = _audioLevels.asStateFlow()

    private val _audioThresholds = MutableStateFlow(AudioThresholds())
    val audioThresholds: StateFlow<AudioThresholds> = _audioThresholds.asStateFlow()

    // Emergency Monitoring State
    private val _emergencyCountdownActive = MutableStateFlow(false)
    val emergencyCountdownActive: StateFlow<Boolean> = _emergencyCountdownActive.asStateFlow()

    private val _emergencyCountdownSeconds = MutableStateFlow(5)
    val emergencyCountdownSeconds: StateFlow<Int> = _emergencyCountdownSeconds.asStateFlow()

    private var countdownJob: Job? = null
    private var lastRecordedSpeed: Float = 0f

    init {
        // Auto-connect on launch if enabled and MAC address exists
        viewModelScope.launch {
            val isAuto = bikeRepository.autoConnectFlow.first()
            val mac = bikeRepository.macAddressFlow.first()
            if (isAuto && mac.isNotBlank()) {
                bikeRepository.connect(mac)
            }
        }

        // Background Emergency Monitoring (Specification 7)
        viewModelScope.launch {
            bikeState.collect { state ->
                // Rapid deceleration check (>10 km/h drop vs last speed) or ESP32 emergencycall packet
                val speedDrop = lastRecordedSpeed - state.speed
                lastRecordedSpeed = state.speed

                if (state.isEmergencyTriggered || speedDrop > 10.0f) {
                    if (!_emergencyCountdownActive.value && !autoCallPaused.value) {
                        triggerEmergencyCountdown()
                    }
                }
            }
        }
    }

    fun triggerEmergencyCountdown() {
        if (_emergencyCountdownActive.value) return
        _emergencyCountdownActive.value = true
        _emergencyCountdownSeconds.value = 5

        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (sec in 5 downTo 1) {
                _emergencyCountdownSeconds.value = sec
                delay(1000L)
            }
            _emergencyCountdownSeconds.value = 0
            if (_emergencyCountdownActive.value && !autoCallPaused.value) {
                dialEmergencyContact(emergencyContact1.value)
            }
            _emergencyCountdownActive.value = false
        }
    }

    fun cancelEmergencyCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        _emergencyCountdownActive.value = false
    }

    fun dialEmergencyContact(phoneNumber: String) {
        val number = phoneNumber.ifBlank { "112" }
        try {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:$number")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            getApplication<Application>().startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getBondedDevices(): List<BluetoothDeviceInfo> = bikeRepository.getBondedDevices()

    fun startBleScan(durationMs: Long = 10000L) {
        bikeRepository.startBleScan(durationMs)
    }

    fun stopBleScan() {
        bikeRepository.stopBleScan()
    }

    fun connect(mac: String? = null) {
        viewModelScope.launch {
            val targetMac = mac?.trim()?.uppercase() ?: macAddress.value.ifBlank { bikeRepository.macAddressFlow.first() }
            if (targetMac.isNotBlank()) {
                bikeRepository.connect(targetMac)
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            bikeRepository.disconnect()
        }
    }

    fun saveSettings(newMac: String, autoConnectEnabled: Boolean, onComplete: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            val cleanedMac = newMac.trim().uppercase()
            bikeRepository.saveMacAddress(cleanedMac)
            bikeRepository.saveAutoConnect(autoConnectEnabled)
            onComplete?.invoke(true)
        }
    }

    fun setAppTheme(theme: AppTheme) {
        viewModelScope.launch {
            bikeRepository.saveAppTheme(theme)
        }
    }

    fun setUiStyle(style: String) {
        viewModelScope.launch {
            bikeRepository.saveUiStyle(style)
        }
    }

    fun setAccentColor(hex: String) {
        viewModelScope.launch {
            bikeRepository.saveAccentColor(hex)
        }
    }

    fun saveEmergencyContacts(c1: String, c2: String, c3: String) {
        viewModelScope.launch {
            bikeRepository.saveEmergencyContacts(c1, c2, c3)
        }
    }

    fun setAutoCallTimerSeconds(seconds: Int) {
        viewModelScope.launch {
            bikeRepository.saveAutoCallTimerSeconds(seconds)
        }
    }

    fun setAutoCallPaused(paused: Boolean) {
        viewModelScope.launch {
            bikeRepository.saveAutoCallPaused(paused)
        }
    }

    fun setImpactSensitivity(sensitivity: Float) {
        val safeSens = kotlin.math.max(if (sensitivity.isNaN() || sensitivity.isInfinite()) 0.01f else sensitivity, 0.01f)
        viewModelScope.launch {
            bikeRepository.saveImpactSensitivity(safeSens)
        }
    }

    fun saveLaunchpadButtons(buttons: List<LaunchpadButton>) {
        viewModelScope.launch {
            bikeRepository.saveLaunchpadButtons(buttons)
        }
    }

    fun savePresets(newPresets: List<Preset>, onComplete: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            bikeRepository.savePresets(newPresets)
            onComplete?.invoke(true)
        }
    }

    fun saveCommandMappings(newMappings: Map<String, String>) {
        viewModelScope.launch {
            bikeRepository.saveCommandMappings(newMappings)
        }
    }

    fun resetCommandMappings() {
        viewModelScope.launch {
            bikeRepository.resetCommandMappings()
        }
    }

    private fun getMappedCommand(actionKey: String, defaultCmd: String): String {
        return commandMappings.value[actionKey] ?: defaultCmd
    }

    fun sendLock() {
        viewModelScope.launch {
            bikeRepository.sendCustomCommand(getMappedCommand("LOCK", "S:LOCK"))
        }
    }

    fun sendUnlock() {
        viewModelScope.launch {
            bikeRepository.sendCustomCommand(getMappedCommand("UNLOCK", "S:UNLOCK"))
        }
    }

    fun sendToggleLock() {
        viewModelScope.launch {
            bikeRepository.sendCustomCommand(getMappedCommand("TOGLOCK", "S:TOGLOCK"))
        }
    }

    fun sendArmOn() {
        viewModelScope.launch {
            bikeRepository.sendCustomCommand(getMappedCommand("ARM_ON", "S:ARM_ON"))
        }
    }

    fun sendArmOff() {
        viewModelScope.launch {
            bikeRepository.sendCustomCommand(getMappedCommand("ARM_OFF", "S:ARM_OFF"))
        }
    }

    fun sendLightOn() {
        viewModelScope.launch {
            bikeRepository.sendCustomCommand(getMappedCommand("LIGHT_HIGH", "L:HIGH"))
        }
    }

    fun sendLightOff() {
        viewModelScope.launch {
            bikeRepository.sendCustomCommand(getMappedCommand("LIGHT_OFF", "L:OFF"))
        }
    }

    fun sendLightLow() {
        viewModelScope.launch {
            bikeRepository.sendCustomCommand(getMappedCommand("LIGHT_LOW", "L:LOW"))
        }
    }

    fun sendLightHigh() {
        viewModelScope.launch {
            bikeRepository.sendCustomCommand(getMappedCommand("LIGHT_HIGH", "L:HIGH"))
        }
    }

    fun sendLightInhibit() {
        viewModelScope.launch {
            bikeRepository.sendCustomCommand(getMappedCommand("LIGHT_INHIBIT", "L:INHIBIT"))
        }
    }

    fun sendSignalLeft() {
        viewModelScope.launch {
            bikeRepository.sendCustomCommand(getMappedCommand("SIGNAL_LEFT", "L:LEFT"))
        }
    }

    fun sendSignalStop() {
        viewModelScope.launch {
            bikeRepository.sendCustomCommand(getMappedCommand("SIGNAL_STOP", "L:STOP"))
        }
    }

    fun sendSignalRight() {
        viewModelScope.launch {
            bikeRepository.sendCustomCommand(getMappedCommand("SIGNAL_RIGHT", "L:RIGHT"))
        }
    }

    fun sendSirenOn() {
        viewModelScope.launch {
            bikeRepository.sendArmOn()
        }
    }

    fun sendSirenOff() {
        viewModelScope.launch {
            bikeRepository.sendArmOff()
        }
    }

    fun sendColor(hex: String) {
        viewModelScope.launch {
            bikeRepository.sendColor(hex)
        }
    }

    fun sendBrightness(value: Int) {
        viewModelScope.launch {
            bikeRepository.sendBrightness(value)
        }
    }

    fun syncClock() {
        viewModelScope.launch {
            bikeRepository.syncClock()
        }
    }

    fun sendPresetCommand(command: String) {
        if (command.isNotBlank()) {
            viewModelScope.launch {
                bikeRepository.sendCustomCommand(command)
            }
        }
    }

    fun sendAudioBeatFrame(frame: String) {
        viewModelScope.launch {
            bikeRepository.sendAudioBeatFrame(frame)
        }
    }

    fun togglePlayPause() {
        systemMediaController.togglePlayPause()
        val isCurrentlyPlaying = mediaState.value.isPlaying
        val cmd = if (!isCurrentlyPlaying) "MEDIA_PLAY" else "MEDIA_PAUSE"
        viewModelScope.launch {
            bikeRepository.sendCustomCommand(cmd)
        }
    }

    fun skipNext() {
        systemMediaController.skipNext()
        viewModelScope.launch {
            bikeRepository.sendCustomCommand("MEDIA_NEXT")
        }
    }

    fun skipPrevious() {
        systemMediaController.skipPrevious()
        viewModelScope.launch {
            bikeRepository.sendCustomCommand("MEDIA_PREV")
        }
    }

    fun sendCustomCommand(command: String) {
        if (command.isNotBlank()) {
            viewModelScope.launch {
                bikeRepository.sendCustomCommand(command)
            }
        }
    }

    fun clearLogs() {
        bikeRepository.clearLogs()
    }

    fun updateAudioThresholds(thresholds: AudioThresholds) {
        val safe = thresholds.sanitized()
        _audioThresholds.value = safe
        systemAudioVisualizer?.updateThresholds(safe)
    }

    fun setBassThresholds(low: Float, high: Float) {
        val safeLow = kotlin.math.max(if (low.isNaN() || low.isInfinite()) 0.01f else low, 0.01f).coerceIn(0.01f, 1.0f)
        val safeHigh = kotlin.math.max(if (high.isNaN() || high.isInfinite()) 0.01f else high, 0.01f).coerceIn(0.01f, 1.0f)
        updateAudioThresholds(audioThresholds.value.copy(bassLow = safeLow, bassHigh = safeHigh))
    }

    fun setMidThresholds(low: Float, high: Float) {
        val safeLow = kotlin.math.max(if (low.isNaN() || low.isInfinite()) 0.01f else low, 0.01f).coerceIn(0.01f, 1.0f)
        val safeHigh = kotlin.math.max(if (high.isNaN() || high.isInfinite()) 0.01f else high, 0.01f).coerceIn(0.01f, 1.0f)
        updateAudioThresholds(audioThresholds.value.copy(midLow = safeLow, midHigh = safeHigh))
    }

    fun setTrebleThresholds(low: Float, high: Float) {
        val safeLow = kotlin.math.max(if (low.isNaN() || low.isInfinite()) 0.01f else low, 0.01f).coerceIn(0.01f, 1.0f)
        val safeHigh = kotlin.math.max(if (high.isNaN() || high.isInfinite()) 0.01f else high, 0.01f).coerceIn(0.01f, 1.0f)
        updateAudioThresholds(audioThresholds.value.copy(trebleLow = safeLow, trebleHigh = safeHigh))
    }

    fun setSensitivity(sensitivity: Float) {
        val safeSens = kotlin.math.max(if (sensitivity.isNaN() || sensitivity.isInfinite()) 0.01f else sensitivity, 0.01f)
        updateAudioThresholds(audioThresholds.value.copy(sensitivity = safeSens))
    }

    fun toggleMusicReactivity(active: Boolean = !_isMusicReactivityActive.value) {
        _isMusicReactivityActive.value = active
        if (active) {
            startMusicReactivity()
        } else {
            stopMusicReactivity()
        }
    }

    private fun startMusicReactivity() {
        if (systemAudioVisualizer == null) {
            systemAudioVisualizer = SystemAudioVisualizer(
                context = getApplication(),
                isMediaPlayingProvider = { mediaState.value.isPlaying },
                onAudioLevels = { levels ->
                    _audioLevels.value = levels.sanitized()
                },
                onBeatFrame = { frame ->
                    if (_isMusicReactivityActive.value) {
                        sendAudioBeatFrame(frame)
                    }
                }
            ).apply {
                updateThresholds(_audioThresholds.value)
            }
        }
        systemAudioVisualizer?.start()
    }

    private fun stopMusicReactivity() {
        systemAudioVisualizer?.stop()
        systemAudioVisualizer = null
        _audioLevels.value = AudioLevels()
    }

    override fun onCleared() {
        super.onCleared()
        systemMediaController.unregisterSessionListener()
        systemAudioVisualizer?.stop()
    }
}
