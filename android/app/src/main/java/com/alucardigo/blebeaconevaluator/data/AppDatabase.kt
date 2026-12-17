package com.alucardigo.blebeaconevaluator.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DeviceEntity::class, BeaconEntity::class, ReadingEntity::class,
        TestSessionEntity::class, TestStepEntity::class,
        GattProfileEntity::class, BeaconConfigEntity::class, AppLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun beaconDao(): BeaconDao
    abstract fun readingDao(): ReadingDao
    abstract fun testSessionDao(): TestSessionDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "beacon_eval.db")
                .fallbackToDestructiveMigration()
                .build().also { INSTANCE = it }
        }
    }
}
