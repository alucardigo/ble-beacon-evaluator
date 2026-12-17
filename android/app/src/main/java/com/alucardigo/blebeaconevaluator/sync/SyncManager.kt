package com.alucardigo.blebeaconevaluator.sync

import android.content.Context
import androidx.work.*
import com.alucardigo.blebeaconevaluator.BuildConfig
import com.alucardigo.blebeaconevaluator.SupabaseManager
import com.alucardigo.blebeaconevaluator.data.AppDatabase
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.serialization.json.*
import java.util.concurrent.TimeUnit

class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    private val db = AppDatabase.getInstance(ctx)
    private val http = HttpClient(OkHttp)

    override suspend fun doWork(): Result {
        return try {
            syncReadings()
            syncSessions()
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private suspend fun syncReadings() {
        val unsynced = db.readingDao().getUnsynced()
        if (unsynced.isEmpty()) return
        val rows = JsonArray(unsynced.map { r ->
            buildJsonObject {
                put("beacon_id", r.beaconId)
                put("device_id", r.deviceId)
                put("rssi", r.rssi)
                r.smoothedRssi?.let { put("smoothed_rssi", it) }
                r.txPower?.let { put("tx_power", it) }
                r.estimatedDistance?.let { put("estimated_distance", it) }
                put("frame_type", r.frameType)
            }
        })
        pushWithFallback("beacon_readings", rows)
        db.readingDao().markSynced(unsynced.map { it.id })
    }

    private suspend fun syncSessions() {
        // shortcut: only syncs sessions in terminal states; active sessions are handled separately
        val sessions = db.testSessionDao().getUnsyncedTerminal()
        sessions.forEach { s ->
            val row = buildJsonObject {
                put("device_id", s.deviceId)
                put("protocol_id", s.protocolId)
                put("status", s.status)
                put("started_at", s.startedAt)
                s.finishedAt?.let { put("finished_at", it) }
                s.notes?.let { put("notes", it) }
            }
            pushWithFallback("test_sessions", row)
            db.testSessionDao().markSynced(s.id)
        }
    }

    // Tries Supabase directly (Singapore); falls back to Cloudflare Worker relay on failure.
    private suspend fun pushWithFallback(table: String, payload: JsonElement) {
        try {
            SupabaseManager.client.postgrest[table].insert(payload)
        } catch (e: Exception) {
            val resp = http.post("${BuildConfig.RELAY_URL}/${table.replace("beacon_readings", "readings").replace("test_sessions", "sessions")}") {
                contentType(ContentType.Application.Json)
                setBody(payload.toString())
            }
            if (resp.status.value !in 200..299) {
                throw Exception("Relay failed: ${resp.status}")
            }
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
