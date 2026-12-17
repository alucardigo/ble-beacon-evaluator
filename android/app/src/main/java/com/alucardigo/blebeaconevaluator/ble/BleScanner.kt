package com.alucardigo.blebeaconevaluator.ble

import android.bluetooth.BluetoothManager
import android.bluetooth.le.*
import android.content.Context
import android.os.ParcelUuid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class BleScanner(context: Context) {

    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val adapter get() = bluetoothManager.adapter
    private val scanner get() = adapter?.bluetoothLeScanner

    private val _beacons = MutableStateFlow<Map<String, DetectedBeacon>>(emptyMap())
    val beacons: StateFlow<Map<String, DetectedBeacon>> = _beacons

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning

    private val smoothers = mutableMapOf<String, RssiSmoother>()

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val beacon = BeaconParser.parse(result)
            val smoother = smoothers.getOrPut(beacon.mac) { RssiSmoother() }
            val smoothedRssi = smoother.update(beacon.rssi).toInt()

            val smoothed = beacon.copy(
                rssi = smoothedRssi,
                distance = beacon.txPower?.let {
                    BeaconParser.estimateDistance(it, smoothedRssi)
                }
            )

            _beacons.value = _beacons.value.toMutableMap().apply {
                put(smoothed.mac, smoothed)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            _scanning.value = false
        }
    }

    fun startScan(iBeaconOnly: Boolean = false) {
        val sc = scanner ?: return

        val filters = if (iBeaconOnly) {
            listOf(
                ScanFilter.Builder()
                    .setManufacturerData(
                        MinewGattProtocol.APPLE_COMPANY_ID,
                        MinewGattProtocol.IBEACON_PREFIX,
                        byteArrayOf(0xFF.toByte(), 0xFF.toByte())
                    )
                    .build()
            )
        } else {
            emptyList()
        }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setReportDelay(0)
            .build()

        sc.startScan(filters, settings, scanCallback)
        _scanning.value = true
    }

    fun stopScan() {
        scanner?.stopScan(scanCallback)
        _scanning.value = false
    }

    fun clearResults() {
        _beacons.value = emptyMap()
        smoothers.clear()
    }
}
