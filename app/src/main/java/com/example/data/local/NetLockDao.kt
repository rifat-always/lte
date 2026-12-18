package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NetLockDao {
    @Query("SELECT * FROM app_rules ORDER BY appLabel ASC")
    fun observeAppRules(): Flow<List<AppRuleEntity>>

    @Query("SELECT * FROM app_rules WHERE enabled = 1")
    suspend fun getEnabledAppRules(): List<AppRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppRule(rule: AppRuleEntity)

    @Query("UPDATE app_rules SET enabled = :enabled WHERE packageName = :packageName")
    suspend fun setAppRuleEnabled(packageName: String, enabled: Boolean)

    @Query("DELETE FROM app_rules WHERE packageName = :packageName")
    suspend fun deleteAppRule(packageName: String)

    @Query("SELECT * FROM mode_logs ORDER BY timestamp DESC LIMIT 40")
    fun observeModeLogs(): Flow<List<ModeLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModeLog(log: ModeLogEntity)

    @Query("DELETE FROM mode_logs")
    suspend fun clearModeLogs()

    @Query("SELECT * FROM ping_records ORDER BY timestamp DESC LIMIT 20")
    fun observePingRecords(): Flow<List<PingRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPingRecord(record: PingRecordEntity)

    @Query("DELETE FROM ping_records")
    suspend fun clearPingRecords()
}
