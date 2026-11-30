package com.soft.koyar.data.repository

import android.content.Context
import com.soft.koyar.data.bluetooth.BluetoothManager
import com.soft.koyar.data.local.SettingsRepository
import com.soft.koyar.data.model.BikeState
import com.soft.koyar.data.model.BluetoothDeviceInfo
import com.soft.koyar.data.model.ConnectionState
import com.soft.koyar.data.model.LaunchpadButton
import com.soft.koyar.data.model.LogMessage
import com.soft.koyar.data.model.Preset
import com.soft.koyar.ui.theme.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository orchestrating Bluetooth device operations and persistent user settings.
 */
class BikeRepository(
    private val bluetoothManager: BluetoothManager,
    private val settingsRepository: SettingsRepository
) {
    constructor(context: Context) : this(
        bluetoothManager = BluetoothManager.getInstance(context.applicationContext),
        settingsRepository = SettingsRepository(context.applicationContext)
    )

    val connectionState: StateFlow<ConnectionState> = bluetoothManager.connectionState
    val bikeState: StateFlow<BikeState> = bluetoothManager.bikeState
    val logs: StateFlow<List<LogMessage>> = bluetoothManager.logs
    val discoveredDevices: StateFlow<List<BluetoothDeviceInfo>> = bluetoothManager.discoveredDevices
    val isScanning: StateFlow<Boolean> = bluetoothManager.isScanning

    val macAddressFlow: Flow<String> = settingsRepository.macAddressFlow
    val autoConnectFlow: Flow<Boolean> = settingsRepository.autoConnectFlow
    val appThemeFlow: Flow<AppTheme> = settingsRepository.appThemeFlow
    val presetsFlow: Flow<List<Preset>> = settingsRepository.presetsFlow
    val commandMappingsFlow: Flow<Map<String, String>> = settingsRepository.commandMappingsFlow

    val uiStyleFlow: Flow<String> = settingsRepository.uiStyleFlow
    val accentColorFlow: Flow<String> = settingsRepository.accentColorFlow
    val emergencyContact1Flow: Flow<String> = settingsRepository.emergencyContact1Flow
    val emergencyContact2Flow: Flow<String> = settingsRepository.emergencyContact2Flow
    val emergencyContact3Flow: Flow<String> = settingsRepository.emergencyContact3Flow
    val autoCallTimerSecondsFlow: Flow<Int> = settingsRepository.autoCallTimerSecondsFlow
    val autoCallPausedFlow: Flow<Boolean> = settingsRepository.autoCallPausedFlow
    val impactSensitivityFlow: Flow<Float> = settingsRepository.impactSensitivityFlow
    val launchpadButtonsFlow: Flow<List<LaunchpadButton>> = settingsRepository.launchpadButtonsFlow

    fun getBondedDevices(): List<BluetoothDeviceInfo> = bluetoothManager.getBondedDevices()

    fun startBleScan(durationMs: Long = 10000L) {
        bluetoothManager.startBleScan(durationMs)
    }

    fun stopBleScan() {
        bluetoothManager.stopBleScan()
    }

    suspend fun connect(macAddress: String) {
        bluetoothManager.connect(macAddress)
    }

    suspend fun connectSavedMac() {
        val mac = settingsRepository.getMacAddress()
        if (mac.isNotBlank()) {
            bluetoothManager.connect(mac)
        }
    }

    suspend fun disconnect() {
        bluetoothManager.disconnect()
    }

    suspend fun sendLock(): Boolean = bluetoothManager.sendLock()
    suspend fun sendUnlock(): Boolean = bluetoothManager.sendUnlock()
    suspend fun sendToggleLock(): Boolean = bluetoothManager.sendToggleLock()
    suspend fun sendArmOn(): Boolean = bluetoothManager.sendArmOn()
    suspend fun sendArmOff(): Boolean = bluetoothManager.sendArmOff()

    suspend fun sendLightOff(): Boolean = bluetoothManager.sendLightOff()
    suspend fun sendLightLow(): Boolean = bluetoothManager.sendLightLow()
    suspend fun sendLightHigh(): Boolean = bluetoothManager.sendLightHigh()
    suspend fun sendLightInhibit(): Boolean = bluetoothManager.sendLightInhibit()

    suspend fun sendSignalLeft(): Boolean = bluetoothManager.sendSignalLeft()
    suspend fun sendSignalStop(): Boolean = bluetoothManager.sendSignalStop()
    suspend fun sendSignalRight(): Boolean = bluetoothManager.sendSignalRight()

    suspend fun sendColor(hex: String): Boolean = bluetoothManager.sendColor(hex)
    suspend fun sendBrightness(value: Int): Boolean = bluetoothManager.sendBrightness(value)
    suspend fun syncClock(timestamp: Long = System.currentTimeMillis() / 1000L): Boolean = bluetoothManager.syncClock(timestamp)
    suspend fun sendAudioBeatFrame(frame: String): Boolean = bluetoothManager.sendAudioBeatFrame(frame)

    suspend fun sendCustomCommand(command: String): Boolean = bluetoothManager.sendCommand(command)

    suspend fun saveMacAddress(macAddress: String) {
        settingsRepository.saveMacAddress(macAddress)
    }

    suspend fun saveAutoConnect(autoConnect: Boolean) {
        settingsRepository.saveAutoConnect(autoConnect)
    }

    suspend fun saveAppTheme(theme: AppTheme) {
        settingsRepository.saveAppTheme(theme)
    }

    suspend fun saveUiStyle(style: String) {
        settingsRepository.saveUiStyle(style)
    }

    suspend fun saveAccentColor(hex: String) {
        settingsRepository.saveAccentColor(hex)
    }

    suspend fun saveEmergencyContacts(c1: String, c2: String, c3: String) {
        settingsRepository.saveEmergencyContacts(c1, c2, c3)
    }

    suspend fun saveAutoCallTimerSeconds(seconds: Int) {
        settingsRepository.saveAutoCallTimerSeconds(seconds)
    }

    suspend fun saveAutoCallPaused(isPaused: Boolean) {
        settingsRepository.saveAutoCallPaused(isPaused)
    }

    suspend fun saveImpactSensitivity(sensitivity: Float) {
        settingsRepository.saveImpactSensitivity(sensitivity)
    }

    suspend fun saveLaunchpadButtons(buttons: List<LaunchpadButton>) {
        settingsRepository.saveLaunchpadButtons(buttons)
    }

    suspend fun savePresets(presets: List<Preset>) {
        settingsRepository.saveAllPresets(presets)
    }

    suspend fun saveCommandMappings(mappings: Map<String, String>) {
        settingsRepository.saveCommandMappings(mappings)
    }

    suspend fun resetCommandMappings() {
        settingsRepository.resetCommandMappings()
    }

    fun clearLogs() {
        bluetoothManager.clearLogs()
    }
}
