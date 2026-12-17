package com.alucardigo.blebeaconevaluator.data

import androidx.room.*
import java.util.UUID

@Entity(tableName = "devices")
data class DeviceEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "device_model") val deviceModel: String,
    @ColumnInfo(name = "android_version") val androidVersion: String,
    @ColumnInfo(name = "app_version") val appVersion: String,
    val label: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "synced") val synced: Boolean = false
)

@Entity(tableName = "beacons")
data class BeaconEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val mac: String,
    val uuid: String? = null,
    val major: Int? = null,
    val minor: Int? = null,
    val manufacturer: String? = null,
    val model: String? = null,
    val firmware: String? = null,
    val hardware: String? = null,
    val label: String? = null,
    @ColumnInfo(name = "first_seen") val firstSeen: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "last_seen") val lastSeen: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "synced") val synced: Boolean = false
)

@Entity(
    tableName = "beacon_readings",
    indices = [Index("beacon_id"), Index("session_id")]
)
data class ReadingEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "beacon_id") val beaconId: String,
    @ColumnInfo(name = "device_id") val deviceId: String,
    @ColumnInfo(name = "session_id") val sessionId: String? = null,
    val rssi: Int,
    @ColumnInfo(name = "smoothed_rssi") val smoothedRssi: Double? = null,
    @ColumnInfo(name = "tx_power") val txPower: Int? = null,
    @ColumnInfo(name = "estimated_distance") val estimatedDistance: Double? = null,
    @ColumnInfo(name = "frame_type") val frameType: String,
    @ColumnInfo(name = "raw_adv_hex") val rawAdvHex: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "synced") val synced: Boolean = false
)

@Entity(tableName = "test_sessions")
data class TestSessionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "device_id") val deviceId: String,
    @ColumnInfo(name = "protocol_id") val protocolId: String,
    val status: String = "in_progress",  // in_progress | completed | aborted
    @ColumnInfo(name = "started_at") val startedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "finished_at") val finishedAt: Long? = null,
    val notes: String? = null,
    @ColumnInfo(name = "synced") val synced: Boolean = false
)

@Entity(
    tableName = "test_steps",
    indices = [Index("session_id")]
)
data class TestStepEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "session_id") val sessionId: String,
    @ColumnInfo(name = "step_number") val stepNumber: Int,
    val instruction: String,
    val status: String = "pending",  // pending | running | pass | fail | skip
    @ColumnInfo(name = "measured_value") val measuredValue: String? = null,
    @ColumnInfo(name = "expected_range") val expectedRange: String? = null,
    @ColumnInfo(name = "started_at") val startedAt: Long? = null,
    @ColumnInfo(name = "completed_at") val completedAt: Long? = null,
    @ColumnInfo(name = "synced") val synced: Boolean = false
)

@Entity(tableName = "gatt_profiles")
data class GattProfileEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "beacon_id") val beaconId: String,
    @ColumnInfo(name = "device_id") val deviceId: String,
    @ColumnInfo(name = "services_json") val servicesJson: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "synced") val synced: Boolean = false
)

@Entity(tableName = "beacon_configs")
data class BeaconConfigEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "beacon_id") val beaconId: String,
    @ColumnInfo(name = "config_json") val configJson: String,
    @ColumnInfo(name = "applied_by") val appliedBy: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "synced") val synced: Boolean = false
)

@Entity(tableName = "app_logs")
data class AppLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "device_id") val deviceId: String,
    val level: String,  // debug | info | warn | error
    val tag: String,
    val message: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "synced") val synced: Boolean = false
)
