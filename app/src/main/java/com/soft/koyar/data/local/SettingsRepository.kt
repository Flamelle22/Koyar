package com.soft.koyar.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.soft.koyar.data.bluetooth.BluetoothManager
import com.soft.koyar.data.model.LaunchpadButton
import com.soft.koyar.data.model.Preset
import com.soft.koyar.ui.theme.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bike_settings")

/**
 * Repository responsible for persisting user settings such as ESP32 MAC Address, Auto-Connect toggle,
 * App Theme selection, Style Selector ("High Contrast" vs "Modern"), Accent Color, Emergency Contacts,
 * Auto-Emergency Call Timer, Crash Sensitivity, Configurable Launchpad, and Command Mappings.
 */
class SettingsRepository(private val context: Context) {

    companion object {
        val KEY_MAC_ADDRESS = stringPreferencesKey("esp32_mac_address")
        val KEY_AUTO_CONNECT = booleanPreferencesKey("auto_connect")
        val KEY_APP_THEME = stringPreferencesKey("app_theme")
        val KEY_UI_STYLE = stringPreferencesKey("ui_style") // "HIGH_CONTRAST" or "MODERN"
        val KEY_ACCENT_COLOR = stringPreferencesKey("accent_color") // Hex string e.g. "#00FF66"

        const val DEFAULT_MAC_ADDRESS = ""
        const val DEFAULT_UI_STYLE = "MODERN"
        const val DEFAULT_ACCENT_COLOR = "#00FF66"

        // Emergency Contacts & Sensitivity
        val KEY_EMERGENCY_CONTACT_1 = stringPreferencesKey("emergency_contact_1")
        val KEY_EMERGENCY_CONTACT_2 = stringPreferencesKey("emergency_contact_2")
        val KEY_EMERGENCY_CONTACT_3 = stringPreferencesKey("emergency_contact_3")
        val KEY_AUTO_CALL_TIMER = intPreferencesKey("auto_call_timer_seconds") // e.g. 5, 10, 15, 30, -1 for paused
        val KEY_AUTO_CALL_PAUSED = booleanPreferencesKey("auto_call_paused")
        val KEY_IMPACT_SENSITIVITY = floatPreferencesKey("impact_sensitivity") // 0f..100f

        const val DEFAULT_EMERGENCY_CONTACT_1 = "112"
        const val DEFAULT_EMERGENCY_CONTACT_2 = "15"
        const val DEFAULT_EMERGENCY_CONTACT_3 = "18"

        // Presets (4)
        val KEY_PRESET_1_NAME = stringPreferencesKey("preset_1_name")
        val KEY_PRESET_1_CMD = stringPreferencesKey("preset_1_cmd")
        val KEY_PRESET_2_NAME = stringPreferencesKey("preset_2_name")
        val KEY_PRESET_2_CMD = stringPreferencesKey("preset_2_cmd")
        val KEY_PRESET_3_NAME = stringPreferencesKey("preset_3_name")
        val KEY_PRESET_3_CMD = stringPreferencesKey("preset_3_cmd")
        val KEY_PRESET_4_NAME = stringPreferencesKey("preset_4_name")
        val KEY_PRESET_4_CMD = stringPreferencesKey("preset_4_cmd")

        val DEFAULT_PRESETS = listOf(
            Preset(1, "Preset 1", "C:P1"),
            Preset(2, "Preset 2", "C:P2"),
            Preset(3, "Preset 3", "C:P3"),
            Preset(4, "Preset 4", "C:P4")
        )

        // Default 3x5 Grid (15 Launchpad Buttons)
        fun getDefaultLaunchpadButtons(): List<LaunchpadButton> {
            return listOf(
                LaunchpadButton(id = 1, label = "Preset 1", command = "C:P1"),
                LaunchpadButton(id = 2, label = "Preset 2", command = "C:P2"),
                LaunchpadButton(id = 3, label = "Preset 3", command = "C:P3"),
                LaunchpadButton(id = 4, label = "Preset 4", command = "C:P4"),
                LaunchpadButton(id = 5, label = "Preset 5", command = "C:P5"),
                LaunchpadButton(id = 6, label = "Preset 6", command = "C:P6"),
                LaunchpadButton(id = 7, label = "Music Mode 1", command = "M:1"),
                LaunchpadButton(id = 8, label = "Music Mode 2", command = "M:2"),
                LaunchpadButton(id = 9, label = "Music Mode 3", command = "M:3"),
                LaunchpadButton(id = 10, label = "Beat A", command = "M:A\n"),
                LaunchpadButton(id = 11, label = "Beat B", command = "M:B\n"),
                LaunchpadButton(id = 12, label = "Beat C", command = "M:C\n"),
                LaunchpadButton(id = 13, label = "Cmd 1", command = "1"),
                LaunchpadButton(id = 14, label = "Cmd 2", command = "2"),
                LaunchpadButton(id = 15, label = "Cmd 3", command = "3")
            )
        }

        // Custom Command Rebindings Keys
        val KEY_CMD_LOCK = stringPreferencesKey("cmd_lock")
        val KEY_CMD_UNLOCK = stringPreferencesKey("cmd_unlock")
        val KEY_CMD_TOGLOCK = stringPreferencesKey("cmd_toglock")
        val KEY_CMD_ARM_ON = stringPreferencesKey("cmd_arm_on")
        val KEY_CMD_ARM_OFF = stringPreferencesKey("cmd_arm_off")
        val KEY_CMD_LIGHT_OFF = stringPreferencesKey("cmd_light_off")
        val KEY_CMD_LIGHT_LOW = stringPreferencesKey("cmd_light_low")
        val KEY_CMD_LIGHT_HIGH = stringPreferencesKey("cmd_light_high")
        val KEY_CMD_LIGHT_INHIBIT = stringPreferencesKey("cmd_light_inhibit")
        val KEY_CMD_SIGNAL_LEFT = stringPreferencesKey("cmd_signal_left")
        val KEY_CMD_SIGNAL_RIGHT = stringPreferencesKey("cmd_signal_right")
        val KEY_CMD_SIGNAL_STOP = stringPreferencesKey("cmd_signal_stop")

        val DEFAULT_COMMAND_MAPPINGS = mapOf(
            "LOCK" to "S:LOCK",
            "UNLOCK" to "S:UNLOCK",
            "TOGLOCK" to "S:TOGLOCK",
            "ARM_ON" to "S:ARM_ON",
            "ARM_OFF" to "S:ARM_OFF",
            "LIGHT_OFF" to "L:OFF",
            "LIGHT_LOW" to "L:LOW",
            "LIGHT_HIGH" to "L:HIGH",
            "LIGHT_INHIBIT" to "L:INHIBIT",
            "SIGNAL_LEFT" to "L:LEFT",
            "SIGNAL_RIGHT" to "L:RIGHT",
            "SIGNAL_STOP" to "L:STOP"
        )
    }

    val macAddressFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_MAC_ADDRESS] ?: DEFAULT_MAC_ADDRESS
    }

    val autoConnectFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_AUTO_CONNECT] ?: false
    }

    val appThemeFlow: Flow<AppTheme> = context.dataStore.data.map { preferences ->
        val rawTheme = preferences[KEY_APP_THEME] ?: AppTheme.DARK_SMOKED.id
        AppTheme.fromId(rawTheme)
    }

    val uiStyleFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_UI_STYLE] ?: DEFAULT_UI_STYLE
    }

    val accentColorFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_ACCENT_COLOR] ?: DEFAULT_ACCENT_COLOR
    }

    val emergencyContact1Flow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_EMERGENCY_CONTACT_1] ?: DEFAULT_EMERGENCY_CONTACT_1
    }

    val emergencyContact2Flow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_EMERGENCY_CONTACT_2] ?: DEFAULT_EMERGENCY_CONTACT_2
    }

    val emergencyContact3Flow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_EMERGENCY_CONTACT_3] ?: DEFAULT_EMERGENCY_CONTACT_3
    }

    val autoCallTimerSecondsFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[KEY_AUTO_CALL_TIMER] ?: 5
    }

    val autoCallPausedFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_AUTO_CALL_PAUSED] ?: false
    }

    val impactSensitivityFlow: Flow<Float> = context.dataStore.data.map { preferences ->
        preferences[KEY_IMPACT_SENSITIVITY] ?: 50f
    }

    val launchpadButtonsFlow: Flow<List<LaunchpadButton>> = context.dataStore.data.map { preferences ->
        val defaults = getDefaultLaunchpadButtons()
        defaults.map { defaultBtn ->
            val labelKey = stringPreferencesKey("launchpad_${defaultBtn.id}_label")
            val cmdKey = stringPreferencesKey("launchpad_${defaultBtn.id}_cmd")
            LaunchpadButton(
                id = defaultBtn.id,
                label = preferences[labelKey] ?: defaultBtn.label,
                command = preferences[cmdKey] ?: defaultBtn.command
            )
        }
    }

    val presetsFlow: Flow<List<Preset>> = context.dataStore.data.map { preferences ->
        listOf(
            Preset(
                id = 1,
                name = preferences[KEY_PRESET_1_NAME] ?: DEFAULT_PRESETS[0].name,
                command = preferences[KEY_PRESET_1_CMD] ?: DEFAULT_PRESETS[0].command
            ),
            Preset(
                id = 2,
                name = preferences[KEY_PRESET_2_NAME] ?: DEFAULT_PRESETS[1].name,
                command = preferences[KEY_PRESET_2_CMD] ?: DEFAULT_PRESETS[1].command
            ),
            Preset(
                id = 3,
                name = preferences[KEY_PRESET_3_NAME] ?: DEFAULT_PRESETS[2].name,
                command = preferences[KEY_PRESET_3_CMD] ?: DEFAULT_PRESETS[2].command
            ),
            Preset(
                id = 4,
                name = preferences[KEY_PRESET_4_NAME] ?: DEFAULT_PRESETS[3].name,
                command = preferences[KEY_PRESET_4_CMD] ?: DEFAULT_PRESETS[3].command
            )
        )
    }

    val commandMappingsFlow: Flow<Map<String, String>> = context.dataStore.data.map { preferences ->
        mapOf(
            "LOCK" to (preferences[KEY_CMD_LOCK] ?: DEFAULT_COMMAND_MAPPINGS["LOCK"]!!),
            "UNLOCK" to (preferences[KEY_CMD_UNLOCK] ?: DEFAULT_COMMAND_MAPPINGS["UNLOCK"]!!),
            "TOGLOCK" to (preferences[KEY_CMD_TOGLOCK] ?: DEFAULT_COMMAND_MAPPINGS["TOGLOCK"]!!),
            "ARM_ON" to (preferences[KEY_CMD_ARM_ON] ?: DEFAULT_COMMAND_MAPPINGS["ARM_ON"]!!),
            "ARM_OFF" to (preferences[KEY_CMD_ARM_OFF] ?: DEFAULT_COMMAND_MAPPINGS["ARM_OFF"]!!),
            "LIGHT_OFF" to (preferences[KEY_CMD_LIGHT_OFF] ?: DEFAULT_COMMAND_MAPPINGS["LIGHT_OFF"]!!),
            "LIGHT_LOW" to (preferences[KEY_CMD_LIGHT_LOW] ?: DEFAULT_COMMAND_MAPPINGS["LIGHT_LOW"]!!),
            "LIGHT_HIGH" to (preferences[KEY_CMD_LIGHT_HIGH] ?: DEFAULT_COMMAND_MAPPINGS["LIGHT_HIGH"]!!),
            "LIGHT_INHIBIT" to (preferences[KEY_CMD_LIGHT_INHIBIT] ?: DEFAULT_COMMAND_MAPPINGS["LIGHT_INHIBIT"]!!),
            "SIGNAL_LEFT" to (preferences[KEY_CMD_SIGNAL_LEFT] ?: DEFAULT_COMMAND_MAPPINGS["SIGNAL_LEFT"]!!),
            "SIGNAL_RIGHT" to (preferences[KEY_CMD_SIGNAL_RIGHT] ?: DEFAULT_COMMAND_MAPPINGS["SIGNAL_RIGHT"]!!),
            "SIGNAL_STOP" to (preferences[KEY_CMD_SIGNAL_STOP] ?: DEFAULT_COMMAND_MAPPINGS["SIGNAL_STOP"]!!)
        )
    }

    suspend fun saveMacAddress(macAddress: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_MAC_ADDRESS] = BluetoothManager.normalizeMacAddress(macAddress)
        }
    }

    suspend fun saveAutoConnect(autoConnect: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_AUTO_CONNECT] = autoConnect
        }
    }

    suspend fun saveAppTheme(theme: AppTheme) {
        context.dataStore.edit { preferences ->
            preferences[KEY_APP_THEME] = theme.id
        }
    }

    suspend fun saveUiStyle(uiStyle: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_UI_STYLE] = uiStyle
        }
    }

    suspend fun saveAccentColor(accentColorHex: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ACCENT_COLOR] = accentColorHex
        }
    }

    suspend fun saveEmergencyContacts(c1: String, c2: String, c3: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_EMERGENCY_CONTACT_1] = c1
            preferences[KEY_EMERGENCY_CONTACT_2] = c2
            preferences[KEY_EMERGENCY_CONTACT_3] = c3
        }
    }

    suspend fun saveAutoCallTimerSeconds(seconds: Int) {
        context.dataStore.edit { preferences ->
            preferences[KEY_AUTO_CALL_TIMER] = seconds
        }
    }

    suspend fun saveAutoCallPaused(isPaused: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_AUTO_CALL_PAUSED] = isPaused
        }
    }

    suspend fun saveImpactSensitivity(sensitivity: Float) {
        context.dataStore.edit { preferences ->
            preferences[KEY_IMPACT_SENSITIVITY] = sensitivity
        }
    }

    suspend fun saveLaunchpadButtons(buttons: List<LaunchpadButton>) {
        context.dataStore.edit { preferences ->
            buttons.forEach { button ->
                val labelKey = stringPreferencesKey("launchpad_${button.id}_label")
                val cmdKey = stringPreferencesKey("launchpad_${button.id}_cmd")
                preferences[labelKey] = button.label
                preferences[cmdKey] = button.command
            }
        }
    }

    suspend fun saveAllPresets(presets: List<Preset>) {
        context.dataStore.edit { preferences ->
            presets.forEach { preset ->
                when (preset.id) {
                    1 -> {
                        preferences[KEY_PRESET_1_NAME] = preset.name
                        preferences[KEY_PRESET_1_CMD] = preset.command
                    }
                    2 -> {
                        preferences[KEY_PRESET_2_NAME] = preset.name
                        preferences[KEY_PRESET_2_CMD] = preset.command
                    }
                    3 -> {
                        preferences[KEY_PRESET_3_NAME] = preset.name
                        preferences[KEY_PRESET_3_CMD] = preset.command
                    }
                    4 -> {
                        preferences[KEY_PRESET_4_NAME] = preset.name
                        preferences[KEY_PRESET_4_CMD] = preset.command
                    }
                }
            }
        }
    }

    suspend fun saveCommandMappings(mappings: Map<String, String>) {
        context.dataStore.edit { preferences ->
            mappings["LOCK"]?.let { preferences[KEY_CMD_LOCK] = it }
            mappings["UNLOCK"]?.let { preferences[KEY_CMD_UNLOCK] = it }
            mappings["TOGLOCK"]?.let { preferences[KEY_CMD_TOGLOCK] = it }
            mappings["ARM_ON"]?.let { preferences[KEY_CMD_ARM_ON] = it }
            mappings["ARM_OFF"]?.let { preferences[KEY_CMD_ARM_OFF] = it }
            mappings["LIGHT_OFF"]?.let { preferences[KEY_CMD_LIGHT_OFF] = it }
            mappings["LIGHT_LOW"]?.let { preferences[KEY_CMD_LIGHT_LOW] = it }
            mappings["LIGHT_HIGH"]?.let { preferences[KEY_CMD_LIGHT_HIGH] = it }
            mappings["LIGHT_INHIBIT"]?.let { preferences[KEY_CMD_LIGHT_INHIBIT] = it }
            mappings["SIGNAL_LEFT"]?.let { preferences[KEY_CMD_SIGNAL_LEFT] = it }
            mappings["SIGNAL_RIGHT"]?.let { preferences[KEY_CMD_SIGNAL_RIGHT] = it }
            mappings["SIGNAL_STOP"]?.let { preferences[KEY_CMD_SIGNAL_STOP] = it }
        }
    }

    suspend fun resetCommandMappings() {
        context.dataStore.edit { preferences ->
            preferences.remove(KEY_CMD_LOCK)
            preferences.remove(KEY_CMD_UNLOCK)
            preferences.remove(KEY_CMD_TOGLOCK)
            preferences.remove(KEY_CMD_ARM_ON)
            preferences.remove(KEY_CMD_ARM_OFF)
            preferences.remove(KEY_CMD_LIGHT_OFF)
            preferences.remove(KEY_CMD_LIGHT_LOW)
            preferences.remove(KEY_CMD_LIGHT_HIGH)
            preferences.remove(KEY_CMD_LIGHT_INHIBIT)
            preferences.remove(KEY_CMD_SIGNAL_LEFT)
            preferences.remove(KEY_CMD_SIGNAL_RIGHT)
            preferences.remove(KEY_CMD_SIGNAL_STOP)
        }
    }

    suspend fun getMacAddress(): String = macAddressFlow.first()
    suspend fun getAutoConnect(): Boolean = autoConnectFlow.first()
}
