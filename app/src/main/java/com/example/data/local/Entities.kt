package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_rules")
data class AppRuleEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val targetModeId: String,
    val revertModeId: String,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "mode_logs")
data class ModeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val modeId: String,
    val source: String, // "Manual", "Timer", "AppRule", "Schedule"
    val note: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "ping_records")
data class PingRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val networkLabel: String,
    val avgMs: Int,
    val minMs: Int,
    val maxMs: Int,
    val jitterMs: Int,
    val packetLossPct: Int,
    val timestamp: Long = System.currentTimeMillis(),
)
