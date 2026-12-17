package com.alucardigo.blebeaconevaluator.ble

import android.bluetooth.le.ScanResult
import android.util.SparseArray
import kotlin.math.pow

data class DetectedBeacon(
    val mac: String,
    val name: String?,
    val uuid: String?,       // iBeacon UUID (formatted with dashes)
    val major: Int?,
    val minor: Int?,
    val rssi: Int,
    val txPower: Int?,       // calibrated TX power at 1m
    val distance: Double?,   // estimated distance in meters
    val rawAdvData: ByteArray,
    val frameType: FrameType,
    val timestamp: Long = System.currentTimeMillis()
) {
    val beaconId: String
        get() = if (uuid != null && major != null && minor != null) {
            "$uuid.$major.$minor"
        } else {
            mac
        }
}

enum class FrameType {
    IBEACON, EDDYSTONE_UID, EDDYSTONE_URL, EDDYSTONE_TLM, ALTBEACON, UNKNOWN
}

object BeaconParser {

    fun parse(result: ScanResult): DetectedBeacon {
        val device = result.device
        val record = result.scanRecord
        val manufacturerData = record?.manufacturerSpecificData

        val ibeacon = manufacturerData?.let { parseIBeacon(it) }

        return if (ibeacon != null) {
            DetectedBeacon(
                mac = device.address,
                name = record?.deviceName,
                uuid = ibeacon.uuid,
                major = ibeacon.major,
                minor = ibeacon.minor,
                rssi = result.rssi,
                txPower = ibeacon.txPower,
                distance = estimateDistance(ibeacon.txPower, result.rssi),
                rawAdvData = record?.bytes ?: ByteArray(0),
                frameType = FrameType.IBEACON
            )
        } else {
            DetectedBeacon(
                mac = device.address,
                name = record?.deviceName,
                uuid = null,
                major = null,
                minor = null,
                rssi = result.rssi,
                txPower = result.txPower.takeIf { it != 127 },
                distance = result.txPower.takeIf { it != 127 }
                    ?.let { estimateDistance(it, result.rssi) },
                rawAdvData = record?.bytes ?: ByteArray(0),
                frameType = FrameType.UNKNOWN
            )
        }
    }

    private data class IBeaconData(
        val uuid: String,
        val major: Int,
        val minor: Int,
        val txPower: Int
    )

    private fun parseIBeacon(manufacturerData: SparseArray<ByteArray>): IBeaconData? {
        val appleData = manufacturerData.get(MinewGattProtocol.APPLE_COMPANY_ID) ?: return null
        if (appleData.size < 23) return null
        if (appleData[0] != 0x02.toByte() || appleData[1] != 0x15.toByte()) return null

        val uuidBytes = appleData.copyOfRange(2, 18)
        val uuid = formatUUID(uuidBytes)
        val major = ((appleData[18].toInt() and 0xFF) shl 8) or (appleData[19].toInt() and 0xFF)
        val minor = ((appleData[20].toInt() and 0xFF) shl 8) or (appleData[21].toInt() and 0xFF)
        val txPower = appleData[22].toInt() // signed byte — calibrated TX at 1m

        return IBeaconData(uuid, major, minor, txPower)
    }

    private fun formatUUID(bytes: ByteArray): String {
        val hex = bytes.joinToString("") { "%02x".format(it) }
        return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-${hex.substring(16, 20)}-${hex.substring(20, 32)}"
    }

    /**
     * Log-distance path-loss model.
     * Same formula as MIPObras-Track NativeAggregator.
     * d = 10^((txPower - rssi) / (10 * n))
     * n = 2.0 (free space — calibrate per environment)
     */
    fun estimateDistance(txPower: Int, rssi: Int, pathLossExponent: Double = 2.0): Double {
        return 10.0.pow((txPower - rssi).toDouble() / (10.0 * pathLossExponent))
    }
}

/**
 * Exponential Moving Average filter for RSSI smoothing.
 * Same approach as MIPObras-Track NativeAggregator.
 */
class RssiSmoother(private val alpha: Double = 0.3) {
    private var smoothedRssi: Double? = null

    fun update(rssi: Int): Double {
        val current = smoothedRssi
        val smoothed = if (current == null) {
            rssi.toDouble()
        } else {
            alpha * rssi + (1 - alpha) * current
        }
        smoothedRssi = smoothed
        return smoothed
    }

    fun reset() { smoothedRssi = null }
    fun current(): Double? = smoothedRssi
}
