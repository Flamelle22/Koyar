package com.soft.koyar

import android.content.Context
import android.content.ContextWrapper
import com.soft.koyar.data.bluetooth.BluetoothManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BluetoothBleTest {

    private fun createDummyContext(): Context {
        return object : ContextWrapper(null) {
            override fun getApplicationContext(): Context = this
            override fun getSystemService(name: String): Any? = null
        }
    }

    @Test
    fun normalizeMacAddress_validatesFormats() {
        assertEquals("AA:BB:CC:DD:EE:FF", BluetoothManager.normalizeMacAddress("aa:bb:cc:dd:ee:ff"))
        assertEquals("00:11:22:33:44:55", BluetoothManager.normalizeMacAddress("001122334455"))
        assertEquals("11:22:33:44:55:66", BluetoothManager.normalizeMacAddress("11-22-33-44-55-66"))
        assertEquals("AA:BB:CC:DD:EE:FF", BluetoothManager.normalizeMacAddress("  AA:BB:CC:DD:EE:FF  "))
    }

    @Test
    fun bleUuid_constantsDefined() {
        assertEquals("4fafc201-1fb5-459e-8fcc-c5c9c331914b", BluetoothManager.SERVICE_UUID_ESP32.toString())
        assertEquals("beb5483e-36e1-4688-b7f5-ea07361b26ae", BluetoothManager.CHAR_UUID_ESP32.toString())
        assertEquals("00002902-0000-1000-8000-00805f9b34fb", BluetoothManager.CCCD_UUID.toString())
    }

    @Test
    fun processIncomingPacket_parsesRxTelemetry() {
        val manager = BluetoothManager(createDummyContext())

        manager.processIncomingPacket("speed:25.4")
        assertEquals(25.4f, manager.bikeState.value.speed, 0.001f)

        manager.processIncomingPacket("distance:12.8")
        assertEquals(12.8f, manager.bikeState.value.distance, 0.001f)

        manager.processIncomingPacket("lock:true")
        assertTrue(manager.bikeState.value.isLocked)

        manager.processIncomingPacket("lock:false")
        assertFalse(manager.bikeState.value.isLocked)

        manager.processIncomingPacket("break:true")
        assertTrue(manager.bikeState.value.isBrakeOn)

        manager.processIncomingPacket("light:true")
        assertTrue(manager.bikeState.value.isLightsOn)

        manager.processIncomingPacket("lastalarme:VibrationAlert")
        assertEquals("VibrationAlert", manager.bikeState.value.lastAlarm)

        manager.processIncomingPacket("typealarme:Motion")
        assertEquals("Motion", manager.bikeState.value.alarmType)

        manager.processIncomingPacket("bl:l")
        assertEquals("l", manager.bikeState.value.turnSignal)

        manager.processIncomingPacket("bl:r")
        assertEquals("r", manager.bikeState.value.turnSignal)

        manager.processIncomingPacket("bl:false")
        assertEquals("off", manager.bikeState.value.turnSignal)

        manager.processIncomingPacket("emergencycall")
        assertTrue(manager.bikeState.value.isEmergencyTriggered)
    }
}
