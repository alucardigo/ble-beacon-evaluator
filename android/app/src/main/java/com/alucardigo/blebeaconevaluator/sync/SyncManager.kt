package com.alucardigo.blebeaconevaluator.sync

import android.content.Context
import android.util.Log
import androidx.work.*
import com.alucardigo.blebeaconevaluator.BuildConfig
import com.alucardigo.blebeaconevaluator.data.AppDatabase
import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.json.*
import java.util.concurrent.TimeUnit

private const val TAG = "BleSync"

class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    private val db = AppDatabase.get(ctx)
    private val http = HttpClient(OkHttp)

    override suspend fun doWork(): Result {
        Log.i(TAG, "SyncWorker started")
        return try {
            syncReadings()
            syncSessions()
            Log.i(TAG, "SyncWorker completed successfully")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "SyncWorker failed: ${e.message}", e)
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private suspend fun syncReadings() {
        val unsynced = db.readingDao().getUnsynced()
        Log.i(TAG, "Unsynced readings: ${unsynced.size}")
        if (unsynced.isEmpty()) return
        val rows = JsonArray(unsynced.map { r ->
            buildJsonObject {
                put("beacon_id", r.beaconId)
                put("device_id", r.deviceId)
                put("rssi", r.rssi)
                put("smoothed_rssi", r.smoothedRssi?.let { JsonPrimitive(it) } ?: JsonNull)
                put("tx_power", r.txPower?.let { JsonPrimitive(it) } ?: JsonNull)
                put("estimated_distance", r.estimatedDistance?.let { JsonPrimitive(it) } ?: JsonNull)
                put("frame_type", r.frameType)
                put("latitude", r.latitude?.let { JsonPrimitive(it) } ?: JsonNull)
                put("longitude", r.longitude?.let { JsonPrimitive(it) } ?: JsonNull)
            }
        })
        postToSupabase("beacon_readings", rows.toString())
        db.readingDao().markSynced(unsynced.map { it.id })
        Log.i(TAG, "Synced ${unsynced.size} readings")
    }

    private suspend fun syncSessions() {
        val sessions = db.testSessionDao().getUnsyncedTerminal()
        Log.i(TAG, "Unsynced sessions: ${sessions.size}")
        for (s in sessions) {
            val row = buildJsonObject {
                put("device_id", s.deviceId)
                put("protocol_id", s.protocolId)
                put("status", s.status)
                put("started_at", s.startedAt.toString())
                s.finishedAt?.let { put("finished_at", it.toString()) }
                s.notes?.let { put("notes", it) }
            }
            postToSupabase("test_sessions", row.toString())
            db.testSessionDao().markSynced(s.id)
        }
    }

    private suspend fun postToSupabase(table: String, body: String) {
        val url = "${BuildConfig.SUPABASE_URL}/rest/v1/$table"
        Log.d(TAG, "POST $url")
        val resp = http.post(url) {
            contentType(ContentType.Application.Json)
            header("apikey", BuildConfig.SUPABASE_KEY)
            header("Authorization", "Bearer ${BuildConfig.SUPABASE_KEY}")
            header("Prefer", "return=minimal")
            setBody(body)
        }
        val status = resp.status.value
        if (status !in 200..299) {
            val respBody = resp.bodyAsText()
            Log.e(TAG, "Supabase $table failed ($status): $respBody")
            // try relay as fallback
            val relayTable = when (table) {
                "beacon_readings" -> "readings"
                "test_sessions" -> "sessions"
                else -> table
            }
            val relayResp = http.post("${BuildConfig.RELAY_URL}/$relayTable") {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
            if (relayResp.status.value !in 200..299) {
                throw Exception("Both Supabase ($status) and relay (${relayResp.status}) failed")
            }
            Log.d(TAG, "Relay push OK: $relayTable")
        } else {
            Log.d(TAG, "Supabase push OK: $table ($status)")
        }
    }
}

object SyncManager {
    fun schedule(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "beacon_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}
