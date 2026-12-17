package com.alucardigo.blebeaconevaluator.ui.screens

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alucardigo.blebeaconevaluator.ble.BleScanner
import com.alucardigo.blebeaconevaluator.data.AppDatabase
import com.alucardigo.blebeaconevaluator.data.BeaconEntity
import com.alucardigo.blebeaconevaluator.data.ReadingEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

class ScannerViewModel(app: Application) : AndroidViewModel(app) {

    val scanner = BleScanner(app)
    private val db = AppDatabase.getInstance(app)
    private val deviceId = getOrCreate(app)

    val beacons get() = scanner.beacons
    val scanning get() = scanner.scanning

    fun startScan(iBeaconOnly: Boolean) {
        scanner.startScan(iBeaconOnly)
        viewModelScope.launch {
            while (isActive) {
                delay(5_000)
                if (!scanner.scanning.value) break
                persistSnapshot()
            }
        }
    }

    fun stopScan() = scanner.stopScan()
    fun clearResults() = scanner.clearResults()

    private suspend fun persistSnapshot() {
        scanner.beacons.value.values.forEach { d ->
            val existing = db.beaconDao().getByMac(d.mac)
            val beaconId = existing?.id ?: UUID.randomUUID().toString()
            db.beaconDao().upsert(BeaconEntity(
                id = beaconId, mac = d.mac,
                uuid = d.uuid?.toString(), major = d.major, minor = d.minor,
            ))
            db.readingDao().insert(ReadingEntity(
                beaconId = beaconId, deviceId = deviceId,
                rssi = d.rssi, smoothedRssi = d.smoothedRssi,
                txPower = d.txPower, estimatedDistance = d.distance,
                frameType = if (d.uuid != null) "ibeacon" else "unknown",
            ))
        }
    }

    private fun getOrCreate(ctx: Context): String {
        val prefs = ctx.getSharedPreferences("ble_eval", Context.MODE_PRIVATE)
        return prefs.getString("device_id", null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString("device_id", it).apply()
        }
    }
}
