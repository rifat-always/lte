package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AppRuleEntity::class, ModeLogEntity::class, PingRecordEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class NetLockDatabase : RoomDatabase() {
    abstract fun netLockDao(): NetLockDao

    companion object {
        @Volatile
        private var instance: NetLockDatabase? = null

        fun getInstance(context: Context): NetLockDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NetLockDatabase::class.java,
                    "netlock_db",
                ).build().also { instance = it }
            }
        }
    }
}
