package com.soft.koyar

import android.content.Context
import android.content.ContextWrapper
import com.soft.koyar.data.bluetooth.BluetoothManager
import com.soft.koyar.data.local.SettingsRepository
import com.soft.koyar.ui.theme.AppTheme
import com.soft.koyar.ui.theme.DarkCinnamonColors
import com.soft.koyar.ui.theme.DarkSmokedFrostedColors
import com.soft.koyar.ui.theme.TronColors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtocolAndCommandsTest {

    private fun createDummyContext(): Context {
        return object : ContextWrapper(null) {
            override fun getApplicationContext(): Context = this
            override fun getSystemService(name: String): Any? = null
        }
    }

    @Test
    fun commandSetAlignment_defaultMappings() {
        val mappings = SettingsRepository.DEFAULT_COMMAND_MAPPINGS
        assertEquals("S:LOCK", mappings["LOCK"])
        assertEquals("S:UNLOCK", mappings["UNLOCK"])
        assertEquals("S:TOGLOCK", mappings["TOGLOCK"])
        assertEquals("S:ARM_ON", mappings["ARM_ON"])
        assertEquals("S:ARM_OFF", mappings["ARM_OFF"])
        assertEquals("L:OFF", mappings["LIGHT_OFF"])
        assertEquals("L:LOW", mappings["LIGHT_LOW"])
        assertEquals("L:HIGH", mappings["LIGHT_HIGH"])
        assertEquals("L:INHIBIT", mappings["LIGHT_INHIBIT"])
        assertEquals("L:LEFT", mappings["SIGNAL_LEFT"])
        assertEquals("L:RIGHT", mappings["SIGNAL_RIGHT"])
        assertEquals("L:STOP", mappings["SIGNAL_STOP"])
    }

    @Test
    fun audioBeatFrame_throttlingEnforced() = runBlocking {
        val manager = BluetoothManager(createDummyContext())

        // Initial frame dispatch
        manager.sendAudioBeatFrame("A")

        // Immediate subsequent frame within <30ms should be throttled
        val immediateResult = manager.sendAudioBeatFrame("B")
        assertFalse("Immediate frame dispatch within 30ms must be throttled", immediateResult)
    }

    @Test
    fun themePalettes_verifyThemesDefined() {
        assertEquals(3, AppTheme.entries.size)
        assertFalse(DarkSmokedFrostedColors.isLight)
        assertFalse(DarkCinnamonColors.isLight)
        assertFalse(TronColors.isLight)
    }
}
