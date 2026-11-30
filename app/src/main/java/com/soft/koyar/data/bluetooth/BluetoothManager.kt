package com.soft.koyar.data.bluetooth

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager as SystemBluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.soft.koyar.data.model.BikeState
import com.soft.koyar.data.model.BluetoothDeviceInfo
import com.soft.koyar.data.model.ConnectionState
import com.soft.koyar.data.model.LogMessage
import com.soft.koyar.widget.BikeAppWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

/**
 * Manages Bluetooth Low Energy (BLE / BluetoothGatt) connection to the ESP32 Bike Controller.
 * Handles continuous line-delimited serial packet parsing (RX) and sending commands with newline delimiter (TX).
 */
class BluetoothManager(context: Context) {

    private val appContext: Context = context.applicationContext

    companion object {
        private const val TAG = "BluetoothManager"

        @Volatile
        private var INSTANCE: BluetoothManager? = null

        fun getInstance(context: Context): BluetoothManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: BluetoothManager(context.applicationContext).also { INSTANCE = it }
            }
        }

        // ESP32 BLE GATT UUIDs
        val SERVICE_UUID_ESP32: UUID = UUID.fromString("4fafc201-1fb5-459e-8fcc-c5c9c331914b")
        val CHAR_UUID_ESP32: UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26ae")
        val CHAR_UUID_ESP32_ALT: UUID = try {
            UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26aae")
        } catch (_: Exception) {
            UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26ae")
        }

        // Nordic UART Service Fallback
        val NORDIC_UART_SERVICE_UUID: UUID = UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e")
        val NORDIC_UART_RX_CHAR_UUID: UUID = UUID.fromString("6e400002-b5a3-f393-e0a9-e50e24dcca9e")
        val NORDIC_UART_TX_CHAR_UUID: UUID = UUID.fromString("6e400003-b5a3-f393-e0a9-e50e24dcca9e")

        // Client Characteristic Configuration Descriptor (CCCD)
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

        private const val MAX_LOG_ENTRIES = 500

        /**
         * Normalizes MAC address by trimming whitespace, converting to uppercase (Locale.ROOT),
         * removing non-hex characters and auto-formatting into XX:XX:XX:XX:XX:XX before usage.
         */
        fun normalizeMacAddress(rawMac: String): String {
            val trimmed = rawMac.trim().uppercase(Locale.ROOT)
            if (trimmed.isEmpty()) return ""

            val cleanHex = trimmed.replace(Regex("[^0-9A-F]"), "")
            if (cleanHex.length == 12) {
                return cleanHex.chunked(2).joinToString(":")
            }

            return trimmed.replace("-", ":").replace(" ", ":")
        }
    }

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val systemManager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? SystemBluetoothManager
        systemManager?.adapter ?: BluetoothAdapter.getDefaultAdapter()
    }

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _bikeState = MutableStateFlow(BikeState())
    val bikeState: StateFlow<BikeState> = _bikeState.asStateFlow()

    private val _logMessages = MutableStateFlow<List<LogMessage>>(emptyList())
    val logMessages: StateFlow<List<LogMessage>> = _logMessages.asStateFlow()
    val logs: StateFlow<List<LogMessage>> = _logMessages.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<BluetoothDeviceInfo>>(emptyList())
    val discoveredDevices: StateFlow<List<BluetoothDeviceInfo>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private var scanCallback: ScanCallback? = null

    private var bluetoothGatt: BluetoothGatt? = null
    private var writeCharacteristic: BluetoothGattCharacteristic? = null
    private var notifyCharacteristic: BluetoothGattCharacteristic? = null

    private var currentTargetMac: String? = null
    private var currentDeviceName: String? = null

    private val rxBuffer = StringBuilder()
    private val bufferLock = Any()
    private val connectionScope = CoroutineScope(Dispatchers.IO + Job())
    private var scanTimeoutJob: Job? = null

    @Volatile
    private var lastAudioFrameTimeMs: Long = 0L

    init {
        connectionScope.launch {
            combine(_connectionState, _bikeState) { conn, bike ->
                conn to bike
            }.collect { (conn, bike) ->
                try {
                    BikeAppWidgetProvider.updateAllWidgets(appContext, conn, bike)
                } catch (e: Exception) {
                    Log.w(TAG, "Erreur mise à jour widget: ${e.message}")
                }
            }
        }
    }

    /**
     * Checks if runtime Bluetooth permissions are granted depending on Android SDK version.
     */
    fun hasBluetoothPermissions(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val connectGranted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
            val scanGranted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
            return connectGranted && scanGranted
        } else {
            val locationGranted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            return locationGranted
        }
    }

    /**
     * Retrieves the list of bonded (paired) Bluetooth devices.
     */
    fun getBondedDevices(): List<BluetoothDeviceInfo> {
        if (!hasBluetoothPermissions()) return emptyList()
        val adapter = bluetoothAdapter ?: return emptyList()
        return try {
            adapter.bondedDevices?.map { device ->
                val devName = try {
                    device.name?.ifBlank { null } ?: "Appareil Bluetooth"
                } catch (e: SecurityException) {
                    "Appareil Bluetooth"
                }
                BluetoothDeviceInfo(
                    name = devName,
                    address = normalizeMacAddress(device.address)
                )
            } ?: emptyList()
        } catch (e: SecurityException) {
            Log.w(TAG, "Permissions limitées pour la liste des appareils appairés: ${e.message}")
            emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Erreur récupération appareils appairés: ${e.message}")
            emptyList()
        }
    }

    /**
     * Starts BLE scanning for active broadcasting devices.
     */
    fun startBleScan(scanDurationMs: Long = 10000L) {
        if (!hasBluetoothPermissions()) {
            addLog("Permission de scan Bluetooth manquante", isIncoming = false)
            return
        }
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            addLog("Bluetooth non disponible ou désactivé", isIncoming = false)
            return
        }
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            addLog("Scanner BLE non disponible sur cet appareil", isIncoming = false)
            return
        }

        stopBleScan()
        _discoveredDevices.value = emptyList()
        _isScanning.value = true
        addLog("Démarrage du scan BLE...", isIncoming = false)

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult?) {
                result?.device?.let { addDiscoveredDevice(it) }
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>?) {
                results?.forEach { result ->
                    result.device?.let { addDiscoveredDevice(it) }
                }
            }

            override fun onScanFailed(errorCode: Int) {
                Log.e(TAG, "Échec du scan BLE: errorCode=$errorCode")
                addLog("Échec du scan BLE: code=$errorCode", isIncoming = false)
                _isScanning.value = false
            }
        }
        scanCallback = callback

        try {
            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()
            scanner.startScan(null, settings, callback)
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException pendant startScan: ${e.message}")
            addLog("Erreur permission scan BLE: ${e.localizedMessage}", isIncoming = false)
            _isScanning.value = false
            return
        } catch (e: Exception) {
            Log.e(TAG, "Erreur pendant startScan: ${e.message}")
            addLog("Erreur scan BLE: ${e.localizedMessage}", isIncoming = false)
            _isScanning.value = false
            return
        }

        scanTimeoutJob?.cancel()
        scanTimeoutJob = connectionScope.launch {
            delay(scanDurationMs)
            if (_isScanning.value) {
                stopBleScan()
            }
        }
    }

    /**
     * Stops active BLE scan.
     */
    fun stopBleScan() {
        scanTimeoutJob?.cancel()
        scanTimeoutJob = null

        if (!_isScanning.value) return
        val callback = scanCallback
        try {
            if (callback != null) {
                bluetoothAdapter?.bluetoothLeScanner?.stopScan(callback)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException pendant stopScan: ${e.message}")
        } catch (e: Exception) {
            Log.w(TAG, "Erreur pendant stopScan: ${e.message}")
        } finally {
            scanCallback = null
            _isScanning.value = false
            addLog("Scan BLE arrêté", isIncoming = false)
        }
    }

    private fun addDiscoveredDevice(device: BluetoothDevice) {
        val devAddress = normalizeMacAddress(device.address)
        if (devAddress.isEmpty()) return

        val devName = try {
            device.name?.ifBlank { null } ?: "Appareil BLE inconnu"
        } catch (e: SecurityException) {
            "Appareil BLE inconnu"
        }

        _discoveredDevices.update { current ->
            val index = current.indexOfFirst { it.address.equals(devAddress, ignoreCase = true) }
            val newDevice = BluetoothDeviceInfo(name = devName, address = devAddress)
            if (index >= 0) {
                val updated = current.toMutableList()
                if (devName != "Appareil BLE inconnu" && current[index].name == "Appareil BLE inconnu") {
                    updated[index] = newDevice
                }
                updated
            } else {
                current + newDevice
            }
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            Log.d(TAG, "onConnectionStateChange: status=$status, newState=$newState")
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                _connectionState.value = ConnectionState.Connecting
                addLog("Connecté au serveur GATT. Demande MTU 512 et recherche de services...", isIncoming = false)
                try {
                    gatt.requestMtu(512)
                } catch (e: SecurityException) {
                    Log.w(TAG, "SecurityException requestMtu: ${e.message}")
                }
                try {
                    gatt.discoverServices()
                } catch (e: SecurityException) {
                    Log.e(TAG, "SecurityException discoverServices: ${e.message}")
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                val mac = currentTargetMac ?: "inconnue"
                _connectionState.value = ConnectionState.Disconnected
                addLog("Déconnecté du serveur GATT $mac (status=$status)", isIncoming = false)
                closeGatt()
            }
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            Log.d(TAG, "onMtuChanged: mtu=$mtu, status=$status")
            addLog("MTU négocié: $mtu bytes (status=$status)", isIncoming = false)
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                val errorMsg = "Échec découverte services (status=$status)"
                addLog(errorMsg, isIncoming = false)
                _connectionState.value = ConnectionState.Error(errorMsg)
                return
            }

            addLog("Services GATT découverts avec succès. Recherche de service compatible...", isIncoming = false)

            val service = gatt.getService(SERVICE_UUID_ESP32)
                ?: gatt.getService(NORDIC_UART_SERVICE_UUID)
                ?: gatt.services.firstOrNull { s -> s.characteristics.isNotEmpty() }

            if (service == null) {
                val errorMsg = "Aucun service GATT compatible trouvé"
                addLog(errorMsg, isIncoming = false)
                _connectionState.value = ConnectionState.Error(errorMsg)
                return
            }

            addLog("Service GATT sélectionné: ${service.uuid}", isIncoming = false)

            var charWrite = service.getCharacteristic(CHAR_UUID_ESP32)
                ?: service.getCharacteristic(CHAR_UUID_ESP32_ALT)
            var charNotify = charWrite

            if (charWrite == null && service.uuid == NORDIC_UART_SERVICE_UUID) {
                charWrite = service.getCharacteristic(NORDIC_UART_RX_CHAR_UUID)
                charNotify = service.getCharacteristic(NORDIC_UART_TX_CHAR_UUID)
            }

            if (charWrite == null) {
                charNotify = service.characteristics.find {
                    (it.properties and (BluetoothGattCharacteristic.PROPERTY_NOTIFY or BluetoothGattCharacteristic.PROPERTY_INDICATE)) != 0
                }
                charWrite = service.characteristics.find {
                    (it.properties and (BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)) != 0
                } ?: charNotify
                if (charNotify == null) {
                    charNotify = charWrite ?: service.characteristics.firstOrNull()
                }
            }

            if (charWrite == null && charNotify == null) {
                val errorMsg = "Aucune caractéristique valide trouvée dans le service ${service.uuid}"
                addLog(errorMsg, isIncoming = false)
                _connectionState.value = ConnectionState.Error(errorMsg)
                return
            }

            writeCharacteristic = charWrite
            notifyCharacteristic = charNotify

            addLog("Caractéristique Écriture: ${charWrite?.uuid}", isIncoming = false)
            addLog("Caractéristique Notification: ${charNotify?.uuid}", isIncoming = false)

            val targetNotify = charNotify
            if (targetNotify != null &&
                (targetNotify.properties and (BluetoothGattCharacteristic.PROPERTY_NOTIFY or BluetoothGattCharacteristic.PROPERTY_INDICATE)) != 0
            ) {
                try {
                    val notifSet = gatt.setCharacteristicNotification(targetNotify, true)
                    addLog("setCharacteristicNotification retourné: $notifSet", isIncoming = false)

                    val descriptor = targetNotify.getDescriptor(CCCD_UUID)
                    if (descriptor != null) {
                        val enableValue = if ((targetNotify.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0) {
                            BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
                        } else {
                            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val writeDescRes = gatt.writeDescriptor(descriptor, enableValue)
                            addLog("writeDescriptor (API 33+) retourné: $writeDescRes", isIncoming = false)
                        } else {
                            @Suppress("DEPRECATION")
                            descriptor.value = enableValue
                            @Suppress("DEPRECATION")
                            val writeDescRes = gatt.writeDescriptor(descriptor)
                            addLog("writeDescriptor legacy retourné: $writeDescRes", isIncoming = false)
                        }
                    } else {
                        addLog("Warning: Descripteur CCCD (00002902...) non trouvé pour la notification", isIncoming = false)
                    }
                } catch (e: SecurityException) {
                    Log.e(TAG, "SecurityException activation notification: ${e.message}")
                    addLog("Erreur permission activation notification: ${e.localizedMessage}", isIncoming = false)
                }
            }

            val mac = currentTargetMac ?: "Inconnu"
            val devName = currentDeviceName ?: try { gatt.device.name ?: "ESP32-Bike" } catch (e: SecurityException) { "ESP32-Bike" }
            _connectionState.value = ConnectionState.Connected(devName, mac)
            addLog("GATT connecté avec succès à $devName ($mac)", isIncoming = false)
        }

        // Modern API 33+
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            handleIncomingBytes(value)
        }

        // Legacy API <33
        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                val value = characteristic.value ?: return
                handleIncomingBytes(value)
            }
        }
    }

    private fun handleIncomingBytes(bytes: ByteArray) {
        if (bytes.isEmpty()) return
        val text = String(bytes, Charsets.UTF_8)
        val linesToProcess = mutableListOf<String>()

        synchronized(bufferLock) {
            rxBuffer.append(text)
            var newlineIndex = rxBuffer.indexOf("\n")
            while (newlineIndex != -1) {
                val line = rxBuffer.substring(0, newlineIndex).replace("\r", "").trim()
                if (line.isNotEmpty()) {
                    linesToProcess.add(line)
                }
                rxBuffer.delete(0, newlineIndex + 1)
                newlineIndex = rxBuffer.indexOf("\n")
            }
        }

        for (line in linesToProcess) {
            processIncomingPacket(line)
        }
    }

    /**
     * Asynchronously connects to the target ESP32 Bluetooth BLE device by MAC Address.
     */
    suspend fun connect(macAddress: String) = withContext(Dispatchers.IO) {
        val cleanedMac = normalizeMacAddress(macAddress)

        if (cleanedMac.isEmpty()) {
            val errorMsg = "Adresse MAC vide. Veuillez saisir une adresse MAC valide."
            _connectionState.value = ConnectionState.Error(errorMsg)
            addLog(errorMsg, isIncoming = false)
            return@withContext
        }

        if (!BluetoothAdapter.checkBluetoothAddress(cleanedMac)) {
            val errorMsg = "Adresse MAC invalide: '$macAddress' (format attendu AA:BB:CC:DD:EE:FF)"
            _connectionState.value = ConnectionState.Error(errorMsg)
            addLog(errorMsg, isIncoming = false)
            return@withContext
        }

        if (!hasBluetoothPermissions()) {
            val errorMsg = "Permission Bluetooth manquante (BLUETOOTH_CONNECT / BLUETOOTH_SCAN non accordée)"
            _connectionState.value = ConnectionState.Error(errorMsg)
            addLog(errorMsg, isIncoming = false)
            return@withContext
        }

        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            val errorMsg = "Bluetooth non disponible ou désactivé sur l'appareil"
            _connectionState.value = ConnectionState.Error(errorMsg)
            addLog(errorMsg, isIncoming = false)
            return@withContext
        }

        stopBleScan()
        disconnectInternal()

        _connectionState.value = ConnectionState.Connecting
        currentTargetMac = cleanedMac
        addLog("Connexion BLE GATT vers $cleanedMac...", isIncoming = false)

        try {
            try {
                adapter.cancelDiscovery()
            } catch (e: SecurityException) {
                addLog("Warning: cancelDiscovery security exception: ${e.message}", isIncoming = false)
            } catch (e: Exception) {
                addLog("Warning: cancelDiscovery failed: ${e.message}", isIncoming = false)
            }

            val bondedDevices: Set<BluetoothDevice>? = try {
                adapter.bondedDevices
            } catch (e: SecurityException) {
                addLog("Warning: bondedDevices security exception: ${e.message}", isIncoming = false)
                null
            }

            val bondedDevice = bondedDevices?.find { it.address.equals(cleanedMac, ignoreCase = true) }
            val targetDevice: BluetoothDevice = if (bondedDevice != null) {
                val devName = try { bondedDevice.name ?: "ESP32" } catch (e: SecurityException) { "ESP32" }
                addLog("Appareil appairé trouvé: $devName ($cleanedMac).", isIncoming = false)
                bondedDevice
            } else {
                addLog("Récupération via getRemoteDevice($cleanedMac)...", isIncoming = false)
                adapter.getRemoteDevice(cleanedMac)
            }

            currentDeviceName = try {
                targetDevice.name ?: "ESP32-Bike"
            } catch (e: SecurityException) {
                "ESP32-Bike"
            }

            addLog("Établissement connexion GATT (connectGatt TRANSPORT_LE)...", isIncoming = false)
            val gatt = targetDevice.connectGatt(
                appContext,
                false,
                gattCallback,
                BluetoothDevice.TRANSPORT_LE
            )
            bluetoothGatt = gatt

        } catch (e: SecurityException) {
            val errorMsg = "Permission Bluetooth manquante: ${e.localizedMessage}"
            Log.e(TAG, errorMsg, e)
            _connectionState.value = ConnectionState.Error(errorMsg)
            addLog(errorMsg, isIncoming = false)
            disconnectInternal()
        } catch (e: Exception) {
            val errorMsg = "Erreur de connexion BLE GATT: ${e.localizedMessage}"
            Log.e(TAG, errorMsg, e)
            _connectionState.value = ConnectionState.Error(errorMsg)
            addLog(errorMsg, isIncoming = false)
            disconnectInternal()
        }
    }

    /**
     * Parses incoming Bluetooth key-value string lines and updates [BikeState].
     * Handles speed:<val>, distance:<val>, lock:true/false, break:true/false, light:true/false,
     * lastalarme:<val>, typealarme:<val>, bl:l, bl:r, bl:false.
     */
    fun processIncomingPacket(packet: String) {
        val trimmed = packet.trim()
        if (trimmed.isEmpty()) return

        addLog(trimmed, isIncoming = true)

        val lowerLine = trimmed.lowercase(Locale.ROOT)
        if (lowerLine == "emergencycall" || lowerLine == "emergency") {
            _bikeState.update { it.copy(isEmergencyTriggered = true, lastUpdated = System.currentTimeMillis()) }
            return
        }
        if (lowerLine == "bl:l" || lowerLine == "bl:left") {
            _bikeState.update { it.copy(turnSignal = "l", lastUpdated = System.currentTimeMillis()) }
            return
        }
        if (lowerLine == "bl:r" || lowerLine == "bl:right") {
            _bikeState.update { it.copy(turnSignal = "r", lastUpdated = System.currentTimeMillis()) }
            return
        }
        if (lowerLine == "bl:false" || lowerLine == "bl:off" || lowerLine == "bl:none") {
            _bikeState.update { it.copy(turnSignal = "off", lastUpdated = System.currentTimeMillis()) }
            return
        }

        val colonIndex = trimmed.indexOf(':')
        if (colonIndex == -1) return

        val key = trimmed.substring(0, colonIndex).trim().lowercase(Locale.ROOT)
        val value = trimmed.substring(colonIndex + 1).trim()
        val valueLower = value.lowercase(Locale.ROOT)

        _bikeState.update { currentState ->
            when (key) {
                "speed" -> {
                    val speedVal = value.toFloatOrNull() ?: currentState.speed
                    currentState.copy(speed = speedVal, lastUpdated = System.currentTimeMillis())
                }
                "distance" -> {
                    val distVal = value.toFloatOrNull() ?: currentState.distance
                    currentState.copy(distance = distVal, lastUpdated = System.currentTimeMillis())
                }
                "lock" -> {
                    val isLocked = valueLower == "true" || valueLower == "1" || valueLower == "locked"
                    currentState.copy(isLocked = isLocked, rawState = if (isLocked) "locked" else "unlocked", lastUpdated = System.currentTimeMillis())
                }
                "break", "brake" -> {
                    val isBrake = valueLower == "true" || valueLower == "1" || valueLower == "on"
                    currentState.copy(isBrakeOn = isBrake, lastUpdated = System.currentTimeMillis())
                }
                "light", "lights" -> {
                    val isLight = valueLower == "true" || valueLower == "1" || valueLower == "on"
                    currentState.copy(isLightsOn = isLight, lastUpdated = System.currentTimeMillis())
                }
                "lastalarme", "lastalarm", "alarm" -> {
                    currentState.copy(lastAlarm = value, lastUpdated = System.currentTimeMillis())
                }
                "typealarme", "typealarm", "alarmtype" -> {
                    currentState.copy(alarmType = value, lastUpdated = System.currentTimeMillis())
                }
                "bl" -> {
                    val sig = when (valueLower) {
                        "l", "left" -> "l"
                        "r", "right" -> "r"
                        else -> "off"
                    }
                    currentState.copy(turnSignal = sig, lastUpdated = System.currentTimeMillis())
                }
                "siren" -> {
                    val isSiren = valueLower == "true" || valueLower == "1" || valueLower == "on"
                    currentState.copy(isSirenOn = isSiren, lastUpdated = System.currentTimeMillis())
                }
                "color" -> {
                    currentState.copy(colorHex = value.uppercase(Locale.ROOT), lastUpdated = System.currentTimeMillis())
                }
                "brightness" -> {
                    val brightVal = value.toIntOrNull() ?: currentState.brightness
                    currentState.copy(brightness = brightVal, lastUpdated = System.currentTimeMillis())
                }
                "state" -> {
                    when (valueLower) {
                        "locked" -> currentState.copy(isLocked = true, rawState = "locked", lastUpdated = System.currentTimeMillis())
                        "unlocked" -> currentState.copy(isLocked = false, rawState = "unlocked", lastUpdated = System.currentTimeMillis())
                        "lights_on", "light_on" -> currentState.copy(isLightsOn = true, lastUpdated = System.currentTimeMillis())
                        "lights_off", "light_off" -> currentState.copy(isLightsOn = false, lastUpdated = System.currentTimeMillis())
                        "alarm_on", "siren_on" -> currentState.copy(isSirenOn = true, lastUpdated = System.currentTimeMillis())
                        "alarm_off", "siren_off" -> currentState.copy(isSirenOn = false, lastUpdated = System.currentTimeMillis())
                        else -> currentState.copy(rawState = value, lastUpdated = System.currentTimeMillis())
                    }
                }
                else -> currentState
            }
        }
    }

    /**
     * Sends a raw string command over Bluetooth BLE GATT.
     * Ensures [rawCommand.trim() + "\n"] is sent with no double newlines or unformatted text.
     */
    suspend fun sendCommand(rawCommand: String): Boolean = withContext(Dispatchers.IO) {
        val trimmed = rawCommand.trim()
        if (trimmed.isEmpty()) return@withContext false

        val gatt = bluetoothGatt
        val char = writeCharacteristic
        if (_connectionState.value !is ConnectionState.Connected || gatt == null || char == null) {
            addLog("Échec de l'envoi '$trimmed': non connecté", isIncoming = false)
            return@withContext false
        }

        try {
            val formatted = "$trimmed\n"
            val dataBytes = formatted.toByteArray(Charsets.UTF_8)

            val writeType = if ((char.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) {
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            } else {
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            }

            val success = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val res = gatt.writeCharacteristic(char, dataBytes, writeType)
                res == BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                char.value = dataBytes
                @Suppress("DEPRECATION")
                char.writeType = writeType
                @Suppress("DEPRECATION")
                gatt.writeCharacteristic(char)
            }

            if (success) {
                addLog(trimmed, isIncoming = false)
                true
            } else {
                addLog("Échec de l'envoi de la commande '$trimmed'", isIncoming = false)
                false
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission manquante pour l'envoi: ${e.message}", e)
            addLog("Erreur permission envoi: ${e.localizedMessage}", isIncoming = false)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Erreur lors de l'envoi de la commande '$trimmed'", e)
            addLog("Erreur envoi: ${e.localizedMessage}", isIncoming = false)
            false
        }
    }

    /**
     * Audio reactivity beat frame sender with ~30-40ms throttling to avoid overwhelming BLE GATT buffer.
     */
    suspend fun sendAudioBeatFrame(frame: String): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastAudioFrameTimeMs < 30L) {
            return false // Throttled
        }
        lastAudioFrameTimeMs = now
        return sendCommand(frame)
    }

    // Security Commands (Requirement 2 Alignment)
    suspend fun sendLock(): Boolean = sendCommand("S:LOCK")
    suspend fun sendUnlock(): Boolean = sendCommand("S:UNLOCK")
    suspend fun sendToggleLock(): Boolean = sendCommand("S:TOGLOCK")
    suspend fun sendArmOn(): Boolean = sendCommand("S:ARM_ON")
    suspend fun sendArmOff(): Boolean = sendCommand("S:ARM_OFF")

    // Lighting Commands (Requirement 2 Alignment)
    suspend fun sendLightOff(): Boolean = sendCommand("L:OFF")
    suspend fun sendLightLow(): Boolean = sendCommand("L:LOW")
    suspend fun sendLightHigh(): Boolean = sendCommand("L:HIGH")
    suspend fun sendLightInhibit(): Boolean = sendCommand("L:INHIBIT")
    suspend fun sendSignalLeft(): Boolean = sendCommand("L:LEFT")
    suspend fun sendSignalRight(): Boolean = sendCommand("L:RIGHT")
    suspend fun sendSignalStop(): Boolean = sendCommand("L:STOP")

    // Custom Commands (Requirement 2 Alignment)
    suspend fun sendColor(hex: String): Boolean = sendCommand("C:COL:${hex.uppercase(Locale.ROOT)}")
    suspend fun sendBrightness(value: Int): Boolean = sendCommand("C:BRI:${value.coerceIn(0, 255)}")
    suspend fun sendPreset(presetIndex: Int): Boolean = sendCommand("C:P$presetIndex")

    // Clock Sync Command (Requirement 2 Alignment)
    suspend fun syncClock(timestamp: Long = System.currentTimeMillis() / 1000L): Boolean = sendCommand("Clo:$timestamp")

    // Legacy / Siren helpers
    suspend fun sendLightOn(): Boolean = sendLightHigh()
    suspend fun sendSirenOn(): Boolean = sendCommand("S:ARM_ON")
    suspend fun sendSirenOff(): Boolean = sendCommand("S:ARM_OFF")

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        disconnectInternal()
    }

    private fun disconnectInternal() {
        stopBleScan()
        closeGatt()
    }

    @Suppress("MissingPermission")
    private fun closeGatt() {
        try {
            bluetoothGatt?.disconnect()
        } catch (e: Exception) {
            Log.w(TAG, "Erreur disconnect GATT: ${e.message}")
        }
        try {
            bluetoothGatt?.close()
        } catch (e: Exception) {
            Log.w(TAG, "Erreur close GATT: ${e.message}")
        } finally {
            bluetoothGatt = null
            writeCharacteristic = null
            notifyCharacteristic = null
            _connectionState.value = ConnectionState.Disconnected
            addLog("Connexion Bluetooth fermée", isIncoming = false)
        }
    }

    private fun addLog(text: String, isIncoming: Boolean) {
        val entry = LogMessage(text = text, isIncoming = isIncoming)
        _logMessages.update { current ->
            val updated = current + entry
            if (updated.size > MAX_LOG_ENTRIES) {
                updated.drop(updated.size - MAX_LOG_ENTRIES)
            } else {
                updated
            }
        }
    }

    fun clearLogs() {
        _logMessages.value = emptyList()
    }
}
