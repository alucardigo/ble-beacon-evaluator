package com.alucardigo.blebeaconevaluator.ui.screens

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.alucardigo.blebeaconevaluator.ble.BleScanner
import com.alucardigo.blebeaconevaluator.data.AppDatabase
import com.alucardigo.blebeaconevaluator.data.BeaconEntity
import com.alucardigo.blebeaconevaluator.data.ReadingEntity
import com.alucardigo.blebeaconevaluator.sync.SyncWorker
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "ScannerVM"

class ScannerViewModel(app: Application) : AndroidViewModel(app) {

    val scanner = BleScanner(app)
    private val db = AppDatabase.get(app)
    private val deviceId = getOrCreate(app)
    private var lastLocation: Location? = null
    private val locationManager = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    val beacons get() = scanner.beacons
    val scanning get() = scanner.scanning

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(loc: Location) { lastLocation = loc }
        override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
        override fun onProviderEnabled(p: String) {}
        override fun onProviderDisabled(p: String) {}
    }

    fun startScan(iBeaconOnly: Boolean) {
        startGps()
        scanner.startScan(iBeaconOnly)
        viewModelScope.launch {
            while (isActive) {
                delay(5_000)
                if (!scanner.scanning.value) break
                persistSnapshot()
            }
        }
    }

    fun stopScan() {
        scanner.stopScan()
        stopGps()
        viewModelScope.launch {
            persistSnapshot()
            triggerSync()
        }
    }

    fun clearResults() = scanner.clearResults()

    private fun startGps() {
        val ctx = getApplication<Application>()
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED
        ) {
            try {
                val provider = when {
                    locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                    locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                    else -> null
                }
                provider?.let {
                    locationManager.requestLocationUpdates(it, 5000L, 5f, locationListener)
                    lastLocation = locationManager.getLastKnownLocation(it)
                    Log.i(TAG, "GPS started: $it, last=${lastLocation?.latitude},${lastLocation?.longitude}")
                }
            } catch (e: Exception) {
                Log.w(TAG, "GPS unavailable: ${e.message}")
            }
        }
    }

    private fun stopGps() {
        try { locationManager.removeUpdates(locationListener) } catch (_: Exception) {}
    }

    private suspend fun persistSnapshot() {
        val loc = lastLocation
        scanner.beacons.value.values.forEach { d ->
            val existing = db.beaconDao().getByMac(d.mac)
            val beaconId = existing?.id ?: UUID.randomUUID().toString()
            db.beaconDao().upsert(BeaconEntity(
                id = beaconId, mac = d.mac,
                uuid = d.uuid?.toString(), major = d.major, minor = d.minor,
            ))
            db.readingDao().insert(ReadingEntity(
                beaconId = beaconId, deviceId = deviceId,
                rssi = d.rssi, smoothedRssi = d.rssi.toDouble(),
                txPower = d.txPower, estimatedDistance = d.distance,
                frameType = if (d.uuid != null) "ibeacon" else "unknown",
                latitude = loc?.latitude,
                longitude = loc?.longitude,
            ))
        }
    }

    private fun triggerSync() {
        val ctx = getApplication<Application>()
        val req = OneTimeWorkRequestBuilder<SyncWorker>().build()
        WorkManager.getInstance(ctx).enqueue(req)
        Log.i(TAG, "Auto-sync triggered after scan stop")
    }

    private fun getOrCreate(ctx: Context): String {
        val prefs = ctx.getSharedPreferences("ble_eval", Context.MODE_PRIVATE)
        return prefs.getString("device_id", null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString("device_id", it).apply()
        }
    }
}
