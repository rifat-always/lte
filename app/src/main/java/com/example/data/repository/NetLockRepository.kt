package com.example.data.repository

import android.content.Context
import com.example.data.local.AppRuleEntity
import com.example.data.local.ModeLogEntity
import com.example.data.local.NetLockDatabase
import com.example.data.local.NetLockPreferences
import com.example.data.local.PingRecordEntity
import com.example.data.local.PreferencesStore
import com.example.data.model.AppLanguage
import com.example.data.model.NetworkMode
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class NetLockRepository(context: Context) {
    private val dao = NetLockDatabase.getInstance(context).netLockDao()
    val prefs = PreferencesStore.getInstance(context)

    val preferences: StateFlow<NetLockPreferences> = prefs.state
    val appRules: Flow<List<AppRuleEntity>> = dao.observeAppRules()
    val modeLogs: Flow<List<ModeLogEntity>> = dao.observeModeLogs()
    val pingRecords: Flow<List<PingRecordEntity>> = dao.observePingRecords()

    suspend fun getEnabledAppRules(): List<AppRuleEntity> = dao.getEnabledAppRules()

    suspend fun saveAppRule(
        packageName: String,
        appLabel: String,
        targetMode: NetworkMode,
        revertMode: NetworkMode,
        enabled: Boolean = true,
    ) {
        dao.upsertAppRule(
            AppRuleEntity(
                packageName = packageName,
                appLabel = appLabel,
                targetModeId = targetMode.id,
                revertModeId = revertMode.id,
                enabled = enabled,
            )
        )
    }

    suspend fun toggleAppRule(packageName: String, enabled: Boolean) {
        dao.setAppRuleEnabled(packageName, enabled)
    }

    suspend fun deleteAppRule(packageName: String) {
        dao.deleteAppRule(packageName)
    }

    suspend fun logModeSwitch(mode: NetworkMode, source: String, note: String) {
        dao.insertModeLog(
            ModeLogEntity(
                modeId = mode.id,
                source = source,
                note = note,
            )
        )
    }

    suspend fun clearModeLogs() = dao.clearModeLogs()

    suspend fun savePingRecord(
        networkLabel: String,
        avgMs: Int,
        minMs: Int,
        maxMs: Int,
        jitterMs: Int,
        packetLossPct: Int,
    ) {
        dao.insertPingRecord(
            PingRecordEntity(
                networkLabel = networkLabel,
                avgMs = avgMs,
                minMs = minMs,
                maxMs = maxMs,
                jitterMs = jitterMs,
                packetLossPct = packetLossPct,
            )
        )
    }

    suspend fun clearPingRecords() = dao.clearPingRecords()

    fun setActiveTargetMode(mode: NetworkMode) = prefs.setActiveTargetMode(mode)
    fun setThemeMode(theme: ThemeMode) = prefs.setThemeMode(theme)
    fun setLanguage(lang: AppLanguage) = prefs.setLanguage(lang)
    fun setVoLteWarningEnabled(enabled: Boolean) = prefs.setVoLteWarningEnabled(enabled)
    fun setAutoOpenRadioInfo(enabled: Boolean) = prefs.setAutoOpenRadioInfo(enabled)
    fun setScreenOffHintEnabled(enabled: Boolean) = prefs.setScreenOffHintEnabled(enabled)
    fun setMonitorEnabled(enabled: Boolean) = prefs.setMonitorEnabled(enabled)
    fun setTimer(endTimeMs: Long, durationMs: Long, targetMode: NetworkMode, revertMode: NetworkMode) =
        prefs.setTimer(endTimeMs, durationMs, targetMode, revertMode)
    fun clearTimer() = prefs.clearTimer()
    fun setSchedule(
        enabled: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        nightMode: NetworkMode,
        dayMode: NetworkMode,
    ) = prefs.setSchedule(enabled, startHour, startMinute, endHour, endMinute, nightMode, dayMode)
}
