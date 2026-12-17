package com.alucardigo.blebeaconevaluator.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BeaconDao {
    @Query("SELECT * FROM beacons ORDER BY last_seen DESC")
    fun getAll(): Flow<List<BeaconEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(beacon: BeaconEntity)

    @Query("SELECT * FROM beacons WHERE mac = :mac LIMIT 1")
    suspend fun getByMac(mac: String): BeaconEntity?

    @Query("UPDATE beacons SET last_seen = :ts WHERE mac = :mac")
    suspend fun touch(mac: String, ts: Long = System.currentTimeMillis())
}

@Dao
interface ReadingDao {
    @Insert
    suspend fun insert(reading: ReadingEntity)

    @Query("SELECT * FROM beacon_readings WHERE beacon_id = :beaconId ORDER BY created_at DESC LIMIT :limit")
    suspend fun getForBeacon(beaconId: String, limit: Int = 100): List<ReadingEntity>

    @Query("SELECT * FROM beacon_readings WHERE synced = 0 LIMIT 200")
    suspend fun getUnsynced(): List<ReadingEntity>

    @Query("UPDATE beacon_readings SET synced = 1 WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>)
}

@Dao
interface TestSessionDao {
    @Insert
    suspend fun insert(session: TestSessionEntity): Long

    @Update
    suspend fun update(session: TestSessionEntity)

    @Query("SELECT * FROM test_sessions ORDER BY started_at DESC LIMIT 50")
    fun getRecent(): Flow<List<TestSessionEntity>>

    @Insert
    suspend fun insertStep(step: TestStepEntity)

    @Update
    suspend fun updateStep(step: TestStepEntity)

    @Query("SELECT * FROM test_steps WHERE session_id = :sessionId ORDER BY step_number")
    suspend fun getSteps(sessionId: String): List<TestStepEntity>

    @Query("SELECT * FROM test_sessions WHERE synced = 0 AND status IN ('completed','aborted')")
    suspend fun getUnsyncedTerminal(): List<TestSessionEntity>

    @Query("UPDATE test_sessions SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: String)
}
