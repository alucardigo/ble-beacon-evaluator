package com.alucardigo.blebeaconevaluator.ble

import java.util.UUID

/**
 * Minew beacon GATT protocol constants.
 * Reverse-engineered from BeaconPlus APK (com.minew.beaconplus).
 * Telink-based BLE SoC with AES-128/ECB authentication.
 */
object MinewGattProtocol {

    // --- Primary Minew Configuration Service ---
    val SERVICE_CONFIG = UUID.fromString("a3c87500-8ed3-4bdf-8a39-a01bebede295")
    val CHAR_AUTH      = UUID.fromString("a3c87501-8ed3-4bdf-8a39-a01bebede295")
    val CHAR_BATTERY   = UUID.fromString("a3c87502-8ed3-4bdf-8a39-a01bebede295")
    val CHAR_READ_CFG  = UUID.fromString("a3c87503-8ed3-4bdf-8a39-a01bebede295")
    val CHAR_DATA_1    = UUID.fromString("a3c87504-8ed3-4bdf-8a39-a01bebede295")
    val CHAR_DATA_2    = UUID.fromString("a3c87505-8ed3-4bdf-8a39-a01bebede295")
    val CHAR_NOTIFY    = UUID.fromString("a3c8750a-8ed3-4bdf-8a39-a01bebede295")
    val CHAR_WRITE     = UUID.fromString("a3c8750b-8ed3-4bdf-8a39-a01bebede295")

    // --- Standard Device Information Service (BLE SIG) ---
    val SERVICE_DEVICE_INFO   = UUID.fromString("0000180a-0000-1000-8000-00805f9b34fb")
    val CHAR_MANUFACTURER     = UUID.fromString("00002a29-0000-1000-8000-00805f9b34fb")
    val CHAR_MODEL_NUMBER     = UUID.fromString("00002a24-0000-1000-8000-00805f9b34fb")
    val CHAR_SERIAL_NUMBER    = UUID.fromString("00002a25-0000-1000-8000-00805f9b34fb")
    val CHAR_HW_REVISION      = UUID.fromString("00002a27-0000-1000-8000-00805f9b34fb")
    val CHAR_FW_REVISION      = UUID.fromString("00002a26-0000-1000-8000-00805f9b34fb")
    val CHAR_SW_REVISION      = UUID.fromString("00002a28-0000-1000-8000-00805f9b34fb")

    // --- OTA Services ---
    val CHAR_TELINK_OTA_WRITE = UUID.fromString("00010203-0405-0607-0809-0a0b0c0d2b12")
    val CHAR_TELINK_OTA_READ  = UUID.fromString("00010203-0405-0607-0809-0a0b0c0d1912")
    val SERVICE_NORDIC_DFU    = UUID.fromString("7f280001-8204-f393-e0a9-e50e24dcca9e")
    val CHAR_NORDIC_DFU       = UUID.fromString("7f280002-8204-f393-e0a9-e50e24dcca9e")

    // --- Standard Descriptors ---
    val DESC_CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    // --- AES Authentication ---
    val DEFAULT_AES_KEY = byteArrayOf(
        0x01, 0x23, 0x45, 0x67,
        0x11, 0x23, 0x45, 0x67,
        0x21, 0x23, 0x45, 0x67,
        0x31, 0x23, 0x45, 0x67
    )
    val AES_SALT = "SZYLWL-MinewTech".toByteArray(Charsets.US_ASCII)

    // --- iBeacon Constants ---
    const val IBEACON_MANUFACTURER_ID = 0x004C  // Apple
    val IBEACON_PREFIX = byteArrayOf(0x02, 0x15) // iBeacon type + length

    // --- Scan Filter ---
    const val APPLE_COMPANY_ID = 0x004C
}
