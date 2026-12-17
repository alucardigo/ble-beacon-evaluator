package com.alucardigo.blebeaconevaluator.ble

import android.bluetooth.*
import android.content.Context
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

/**
 * Manages GATT connections to Minew beacons for configuration.
 * Uses the protocol reverse-engineered from BeaconPlus APK.
 */
class GattConnector(private val context: Context) {

    companion object {
        private const val TAG = "GattConnector"
    }

    sealed class ConnectionState {
        data object Disconnected : ConnectionState()
        data object Connecting : ConnectionState()
        data object Authenticating : ConnectionState()
        data object Connected : ConnectionState()
        data class Error(val message: String) : ConnectionState()
    }

    data class BeaconConfig(
        val uuid: String?,
        val major: Int?,
        val minor: Int?,
        val txPower: Int?,
        val advInterval: Int?,
        val battery: Int?,
        val manufacturer: String?,
        val model: String?,
        val firmware: String?,
        val hardware: String?,
        val serial: String?
    )

    data class GattServiceMap(
        val services: List<GattServiceInfo>
    )

    data class GattServiceInfo(
        val uuid: String,
        val characteristics: List<GattCharInfo>
    )

    data class GattCharInfo(
        val uuid: String,
        val properties: Int,
        val value: ByteArray? = null
    )

    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val state: StateFlow<ConnectionState> = _state

    private var gatt: BluetoothGatt? = null
    private var configCallback: ((BeaconConfig?) -> Unit)? = null
    private var discoveryCallback: ((GattServiceMap) -> Unit)? = null

    fun connect(device: BluetoothDevice, password: String = "minew123") {
        _state.value = ConnectionState.Connecting
        gatt = device.connectGatt(context, false, object : BluetoothGattCallback() {

            override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
                when (newState) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        Log.i(TAG, "Connected to ${device.address}, discovering services")
                        g.discoverServices()
                    }
                    BluetoothProfile.STATE_DISCONNECTED -> {
                        _state.value = ConnectionState.Disconnected
                        Log.i(TAG, "Disconnected from ${device.address}")
                    }
                }
            }

            override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    _state.value = ConnectionState.Error("Service discovery failed: $status")
                    return
                }

                val serviceMap = g.services.map { svc ->
                    GattServiceInfo(
                        uuid = svc.uuid.toString(),
                        characteristics = svc.characteristics.map { ch ->
                            GattCharInfo(uuid = ch.uuid.toString(), properties = ch.properties)
                        }
                    )
                }
                discoveryCallback?.invoke(GattServiceMap(serviceMap))

                val configService = g.getService(MinewGattProtocol.SERVICE_CONFIG)
                if (configService != null) {
                    _state.value = ConnectionState.Authenticating
                    subscribeNotifications(g, configService)
                    authenticate(g, configService, password)
                } else {
                    _state.value = ConnectionState.Connected
                    readDeviceInfo(g)
                }
            }

            override fun onCharacteristicRead(
                g: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray,
                status: Int
            ) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    handleCharRead(characteristic.uuid, value)
                }
            }

            @Suppress("DEPRECATION")
            override fun onCharacteristicChanged(
                g: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic
            ) {
                val value = characteristic.value ?: return
                handleNotification(characteristic.uuid, value)
            }

            override fun onCharacteristicWrite(
                g: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int
            ) {
                Log.d(TAG, "Write to ${characteristic.uuid}: status=$status")
            }
        })
    }

    fun disconnect() {
        gatt?.disconnect()
        gatt?.close()
        gatt = null
        _state.value = ConnectionState.Disconnected
    }

    fun onConfigRead(callback: (BeaconConfig?) -> Unit) {
        configCallback = callback
    }

    fun onServicesDiscovered(callback: (GattServiceMap) -> Unit) {
        discoveryCallback = callback
    }

    // --- Authentication ---

    private fun authenticate(gatt: BluetoothGatt, service: BluetoothGattService, password: String) {
        val authChar = service.getCharacteristic(MinewGattProtocol.CHAR_AUTH)
        if (authChar == null) {
            _state.value = ConnectionState.Error("Auth characteristic not found")
            return
        }
        val encrypted = encryptPassword(password)
        authChar.value = encrypted
        gatt.writeCharacteristic(authChar)
    }

    private fun encryptPassword(password: String): ByteArray {
        val paddedPassword = password.toByteArray(Charsets.UTF_8).copyOf(16)
        return aesEncrypt(MinewGattProtocol.DEFAULT_AES_KEY, paddedPassword)
    }

    private fun aesEncrypt(key: ByteArray, data: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/ECB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"))
        return cipher.doFinal(data)
    }

    // --- Notification Subscription ---

    private fun subscribeNotifications(gatt: BluetoothGatt, service: BluetoothGattService) {
        val notifyChar = service.getCharacteristic(MinewGattProtocol.CHAR_NOTIFY) ?: return
        gatt.setCharacteristicNotification(notifyChar, true)
        val desc = notifyChar.getDescriptor(MinewGattProtocol.DESC_CCCD) ?: return
        desc.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        gatt.writeDescriptor(desc)
    }

    // --- Read Device Info (standard BLE SIG service) ---

    private val deviceInfoBuffer = mutableMapOf<String, String>()

    private fun readDeviceInfo(gatt: BluetoothGatt) {
        val diService = gatt.getService(MinewGattProtocol.SERVICE_DEVICE_INFO) ?: return
        val chars = listOf(
            MinewGattProtocol.CHAR_MANUFACTURER,
            MinewGattProtocol.CHAR_MODEL_NUMBER,
            MinewGattProtocol.CHAR_SERIAL_NUMBER,
            MinewGattProtocol.CHAR_HW_REVISION,
            MinewGattProtocol.CHAR_FW_REVISION
        )
        // BLE allows one read at a time — queue them
        // shortcut: read first, chain the rest in onCharacteristicRead
        val first = diService.getCharacteristic(chars[0]) ?: return
        gatt.readCharacteristic(first)
    }

    // --- Response Handlers ---

    private fun handleCharRead(uuid: java.util.UUID, value: ByteArray) {
        val strValue = String(value, Charsets.UTF_8).trim('\u0000')
        when (uuid) {
            MinewGattProtocol.CHAR_MANUFACTURER -> deviceInfoBuffer["manufacturer"] = strValue
            MinewGattProtocol.CHAR_MODEL_NUMBER -> deviceInfoBuffer["model"] = strValue
            MinewGattProtocol.CHAR_SERIAL_NUMBER -> deviceInfoBuffer["serial"] = strValue
            MinewGattProtocol.CHAR_HW_REVISION -> deviceInfoBuffer["hardware"] = strValue
            MinewGattProtocol.CHAR_FW_REVISION -> deviceInfoBuffer["firmware"] = strValue
            MinewGattProtocol.CHAR_BATTERY -> {
                val battery = if (value.isNotEmpty()) value[0].toInt() and 0xFF else null
                configCallback?.invoke(
                    BeaconConfig(
                        uuid = null, major = null, minor = null,
                        txPower = null, advInterval = null,
                        battery = battery,
                        manufacturer = deviceInfoBuffer["manufacturer"],
                        model = deviceInfoBuffer["model"],
                        firmware = deviceInfoBuffer["firmware"],
                        hardware = deviceInfoBuffer["hardware"],
                        serial = deviceInfoBuffer["serial"]
                    )
                )
            }
        }
    }

    private fun handleNotification(uuid: java.util.UUID, value: ByteArray) {
        when (uuid) {
            MinewGattProtocol.CHAR_NOTIFY -> {
                // Auth response or config notification
                if (value.isNotEmpty() && value[0] == 0x01.toByte()) {
                    _state.value = ConnectionState.Connected
                    Log.i(TAG, "Authentication successful")
                    readConfig()
                } else {
                    _state.value = ConnectionState.Error("Authentication failed")
                }
            }
        }
    }

    private fun readConfig() {
        val g = gatt ?: return
        val service = g.getService(MinewGattProtocol.SERVICE_CONFIG) ?: return
        val readChar = service.getCharacteristic(MinewGattProtocol.CHAR_READ_CFG) ?: return
        g.readCharacteristic(readChar)
    }
}
