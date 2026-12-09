package com.soft.koyar

import com.soft.koyar.data.local.SettingsRepository
import com.soft.koyar.data.model.BikeState
import com.soft.koyar.data.model.ConnectionState
import com.soft.koyar.data.model.LogMessage
import com.soft.koyar.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BikeDataTest {

    @Test
    fun defaultBikeState_isLocked() {
        val state = BikeState()
        assertTrue(state.isLocked)
        assertEquals(0.0f, state.speed, 0.001f)
        assertEquals(0.0f, state.distance, 0.001f)
        assertFalse(state.isLightsOn)
        assertFalse(state.isBrakeOn)
        assertFalse(state.isSirenOn)
        assertEquals("None", state.lastAlarm)
        assertEquals("None", state.alarmType)
        assertEquals("off", state.turnSignal)
        assertEquals("locked", state.rawState)
        assertEquals(-68, state.rssi)
        assertFalse(state.isEmergencyTriggered)
    }

    @Test
    fun logMessage_formatTime() {
        val log = LogMessage(timestamp = 1600000000000L, text = "state:locked", isIncoming = true)
        assertTrue(log.isIncoming)
        assertEquals("state:locked", log.text)
        assertTrue(log.formattedTime.isNotEmpty())
    }

    @Test
    fun connectionState_types() {
        val disconnected: ConnectionState = ConnectionState.Disconnected
        val connecting: ConnectionState = ConnectionState.Connecting
        val connected: ConnectionState = ConnectionState.Connected("ESP32", "00:11:22:33:44:55")
        val error: ConnectionState = ConnectionState.Error("Failed")

        assertTrue(disconnected is ConnectionState.Disconnected)
        assertTrue(connecting is ConnectionState.Connecting)
        assertTrue(connected is ConnectionState.Connected)
        assertTrue(error is ConnectionState.Error)
    }

    @Test
    fun preset_defaultCommandsAligned() {
        val presets = SettingsRepository.DEFAULT_PRESETS
        assertEquals(4, presets.size)
        assertEquals("C:P1", presets[0].command)
        assertEquals("C:P2", presets[1].command)
        assertEquals("C:P3", presets[2].command)
        assertEquals("C:P4", presets[3].command)
    }

    @Test
    fun launchpad_default12Buttons() {
        val buttons = SettingsRepository.getDefaultLaunchpadButtons()
        assertEquals(12, buttons.size)
        // Pads 1..6: Presets
        assertEquals(1, buttons[0].id)
        assertEquals("Preset 1", buttons[0].label)
        assertEquals("C:P1", buttons[0].command)
        assertEquals(6, buttons[5].id)
        assertEquals("Preset 6", buttons[5].label)
        assertEquals("C:P6", buttons[5].command)
        // Pads 7..12: Manual Beats / Custom Commands
        assertEquals(7, buttons[6].id)
        assertEquals("Beat A", buttons[6].label)
        assertEquals("A", buttons[6].command)
        assertEquals(12, buttons[11].id)
        assertEquals("Beat c", buttons[11].label)
        assertEquals("c", buttons[11].command)
    }

    @Test
    fun appTheme_fromIdFallback() {
        assertEquals(AppTheme.DARK_SMOKED, AppTheme.fromId("dark_smoked"))
        assertEquals(AppTheme.DARK_SMOKED, AppTheme.fromId("dark_pitch_black"))
        assertEquals(AppTheme.DARK_CINNAMON, AppTheme.fromId("dark_cinnamon"))
        assertEquals(AppTheme.TRON, AppTheme.fromId("tron"))
        assertEquals(AppTheme.DARK_SMOKED, AppTheme.fromId("invalid_theme"))
    }
}
