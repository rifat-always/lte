package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppRuleEntity
import com.example.data.local.ModeLogEntity
import com.example.data.local.NetLockPreferences
import com.example.data.local.PingRecordEntity
import com.example.data.model.AppLanguage
import com.example.data.model.InstalledAppItem
import com.example.data.model.NetworkMode
import com.example.data.repository.NetLockRepository
import com.example.service.NetLockMonitorService
import com.example.system.PingProbeEngine
import com.example.system.PingResult
import com.example.system.RadioInfoLauncher
import com.example.system.TelemetrySnapshot
import com.example.system.TelephonySnapshotReader
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PermissionStatus(
    val usageAccess: Boolean = false,
    val notifications: Boolean = false,
    val phoneState: Boolean = false,
)

data class NetLockUiState(
    val prefs: NetLockPreferences = NetLockPreferences(),
    val telemetry: TelemetrySnapshot = TelemetrySnapshot(),
    val permissions: PermissionStatus = PermissionStatus(),
    val appRules: List<AppRuleEntity> = emptyList(),
    val modeLogs: List<ModeLogEntity> = emptyList(),
    val pingRecords: List<PingRecordEntity> = emptyList(),
    val installedApps: List<InstalledAppItem> = emptyList(),
    val remainingTimerMs: Long = 0L,
    val isPinging: Boolean = false,
    val livePingSamples: List<Int?> = emptyList(),
    val lastPingResult: PingResult? = null,
    val statusBannerMessage: String? = null,
)

class NetLockViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = NetLockRepository(appContext)

    private val telemetryFlow = MutableStateFlow(TelephonySnapshotReader.read(appContext))
    private val permissionsFlow = MutableStateFlow(readPermissions())
    private val installedAppsFlow = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    private val remainingTimerMsFlow = MutableStateFlow(0L)
    private val isPingingFlow = MutableStateFlow(false)
    private val livePingSamplesFlow = MutableStateFlow<List<Int?>>(emptyList())
    private val lastPingResultFlow = MutableStateFlow<PingResult?>(null)
    private val statusBannerFlow = MutableStateFlow<String?>(null)

    private data class ExtraState(
        val installedApps: List<InstalledAppItem>,
        val remainingTimerMs: Long,
        val isPinging: Boolean,
        val livePingSamples: List<Int?>,
        val lastPingResult: PingResult?,
        val statusBannerMessage: String?,
    )

    private val extraStateFlow = combine(
        installedAppsFlow,
        remainingTimerMsFlow,
        isPingingFlow,
        livePingSamplesFlow,
        combine(lastPingResultFlow, statusBannerFlow) { last, banner -> last to banner },
    ) { apps, rem, pinging, samples, pair ->
        ExtraState(
            installedApps = apps,
            remainingTimerMs = rem,
            isPinging = pinging,
            livePingSamples = samples,
            lastPingResult = pair.first,
            statusBannerMessage = pair.second,
        )
    }

    val uiState: StateFlow<NetLockUiState> = combine(
        combine(
            repository.preferences,
            telemetryFlow,
            permissionsFlow,
        ) { prefs, telemetry, perms -> Triple(prefs, telemetry, perms) },
        combine(
            repository.appRules,
            repository.modeLogs,
            repository.pingRecords,
        ) { rules, logs, pings -> Triple(rules, logs, pings) },
        extraStateFlow,
    ) { first, second, extra ->
        NetLockUiState(
            prefs = first.first,
            telemetry = first.second,
            permissions = first.third,
            appRules = second.first,
            modeLogs = second.second,
            pingRecords = second.third,
            installedApps = extra.installedApps,
            remainingTimerMs = extra.remainingTimerMs,
            isPinging = extra.isPinging,
            livePingSamples = extra.livePingSamples,
            lastPingResult = extra.lastPingResult,
            statusBannerMessage = extra.statusBannerMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NetLockUiState(),
    )

    init {
        startTelemetryPolling()
        startTimerTicker()
        loadInstalledApps()
    }

    private fun readPermissions(): PermissionStatus = PermissionStatus(
        usageAccess = RadioInfoLauncher.hasUsageStatsPermission(appContext),
        notifications = RadioInfoLauncher.hasNotificationPermission(appContext),
        phoneState = RadioInfoLauncher.hasPhoneStatePermission(appContext),
    )

    fun refreshSystemState() {
        permissionsFlow.value = readPermissions()
        telemetryFlow.value = TelephonySnapshotReader.read(appContext)
    }

    fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            installedAppsFlow.value = RadioInfoLauncher.listLaunchableApps(appContext)
        }
    }

    private fun startTelemetryPolling() {
        viewModelScope.launch {
            while (isActive) {
                telemetryFlow.value = TelephonySnapshotReader.read(appContext)
                permissionsFlow.value = readPermissions()
                delay(4000L)
            }
        }
    }

    private fun startTimerTicker() {
        viewModelScope.launch {
            while (isActive) {
                val endMs = repository.preferences.value.timerEndTimeMs
                val rem = (endMs - System.currentTimeMillis()).coerceAtLeast(0L)
                remainingTimerMsFlow.value = rem
                delay(500L)
            }
        }
    }

    fun selectNetworkMode(mode: NetworkMode, openRadioInfoIfEnabled: Boolean = true) {
        repository.setActiveTargetMode(mode)
        RadioInfoLauncher.copyToClipboard(appContext, "NetLock Mode", mode.radioInfoOption)
        viewModelScope.launch {
            repository.logModeSwitch(
                mode = mode,
                source = "Manual",
                note = "Requested ${mode.radioInfoOption}",
            )
        }
        val shouldOpen = openRadioInfoIfEnabled && repository.preferences.value.autoOpenRadioInfo
        if (shouldOpen) {
            val outcome = RadioInfoLauncher.openRadioInfo(appContext)
            statusBannerFlow.value = if (outcome.usedFallback) {
                "Copied \"${mode.radioInfoOption}\" • Opened ${outcome.destinationLabel}"
            } else {
                "Select \"${mode.radioInfoOption}\" in ${outcome.destinationLabel}"
            }
        } else {
            statusBannerFlow.value = "Target set to ${mode.titleEn} • \"${mode.radioInfoOption}\" copied"
        }
    }

    fun openRadioInfoNow() {
        val active = repository.preferences.value.activeTargetMode
        val outcome = RadioInfoLauncher.openRadioInfo(appContext)
        statusBannerFlow.value = "Select \"${active.radioInfoOption}\" in ${outcome.destinationLabel}"
    }

    fun resetToAutoMode() {
        selectNetworkMode(NetworkMode.AUTO_2G_3G_4G, openRadioInfoIfEnabled = true)
    }

    fun startTimer(durationMinutes: Int, targetMode: NetworkMode, revertMode: NetworkMode) {
        val durationMs = durationMinutes.coerceAtLeast(1) * 60_000L
        val endMs = System.currentTimeMillis() + durationMs
        repository.setTimer(endMs, durationMs, targetMode, revertMode)
        repository.setActiveTargetMode(targetMode)
        remainingTimerMsFlow.value = durationMs
        viewModelScope.launch {
            repository.logModeSwitch(
                mode = targetMode,
                source = "Timer",
                note = "${durationMinutes}m timer → reverts to ${revertMode.titleEn}",
            )
        }
        NetLockMonitorService.startOrRefresh(appContext)
        statusBannerFlow.value = "${durationMinutes}m timer started for ${targetMode.titleEn} (reverts to ${revertMode.titleEn})"
    }

    fun extendTimerBy15Minutes() {
        val prefs = repository.preferences.value
        val base = prefs.timerEndTimeMs.coerceAtLeast(System.currentTimeMillis())
        val added = 15 * 60_000L
        repository.setTimer(
            endTimeMs = base + added,
            durationMs = (prefs.timerDurationMs + added).coerceAtLeast(added),
            targetMode = prefs.timerMode,
            revertMode = prefs.timerRevertMode,
        )
        NetLockMonitorService.startOrRefresh(appContext)
        statusBannerFlow.value = "Timer extended by 15 minutes"
    }

    fun cancelTimer() {
        repository.clearTimer()
        remainingTimerMsFlow.value = 0L
        val prefs = repository.preferences.value
        if (!prefs.monitorEnabled && !prefs.scheduleEnabled) {
            NetLockMonitorService.stop(appContext)
        }
        statusBannerFlow.value = "Countdown timer canceled"
    }

    fun toggleAppMonitor(enabled: Boolean) {
        if (enabled && !RadioInfoLauncher.hasUsageStatsPermission(appContext)) {
            RadioInfoLauncher.openUsageAccessSettings(appContext)
            statusBannerFlow.value = "Grant Usage Access so NetLock can detect selected apps"
            return
        }
        repository.setMonitorEnabled(enabled)
        if (enabled) {
            NetLockMonitorService.startOrRefresh(appContext)
            statusBannerFlow.value = "Per-app auto-switch monitor is active"
        } else if (repository.preferences.value.timerEndTimeMs <= System.currentTimeMillis() &&
            !repository.preferences.value.scheduleEnabled
        ) {
            NetLockMonitorService.stop(appContext)
            statusBannerFlow.value = "Per-app monitor paused"
        }
    }

    fun saveAppRule(app: InstalledAppItem, targetMode: NetworkMode, revertMode: NetworkMode) {
        viewModelScope.launch {
            repository.saveAppRule(app.packageName, app.label, targetMode, revertMode, true)
            statusBannerFlow.value = "Rule saved: ${app.label} → ${targetMode.titleEn}"
        }
    }

    fun toggleRuleEnabled(packageName: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleAppRule(packageName, enabled)
        }
    }

    fun deleteRule(packageName: String) {
        viewModelScope.launch {
            repository.deleteAppRule(packageName)
            statusBannerFlow.value = "App rule removed"
        }
    }

    fun updateSchedule(
        enabled: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        nightMode: NetworkMode,
        dayMode: NetworkMode,
    ) {
        repository.setSchedule(enabled, startHour, startMinute, endHour, endMinute, nightMode, dayMode)
        if (enabled) {
            NetLockMonitorService.startOrRefresh(appContext)
            statusBannerFlow.value = "Sleep Saver schedule armed"
        } else if (!repository.preferences.value.monitorEnabled &&
            repository.preferences.value.timerEndTimeMs <= System.currentTimeMillis()
        ) {
            NetLockMonitorService.stop(appContext)
        }
    }

    fun runPingTest() {
        if (isPingingFlow.value) return
        viewModelScope.launch {
            isPingingFlow.value = true
            livePingSamplesFlow.value = emptyList()
            val result = PingProbeEngine.runProbe(sampleCount = 5) { partial ->
                livePingSamplesFlow.value = partial
            }
            lastPingResultFlow.value = result
            isPingingFlow.value = false
            if (result.reachable) {
                repository.savePingRecord(
                    networkLabel = telemetryFlow.value.radioBadge,
                    avgMs = result.avgMs,
                    minMs = result.minMs,
                    maxMs = result.maxMs,
                    jitterMs = result.jitterMs,
                    packetLossPct = result.packetLossPct,
                )
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearModeLogs()
            statusBannerFlow.value = "Mode history cleared"
        }
    }

    fun clearPingHistory() {
        viewModelScope.launch {
            repository.clearPingRecords()
        }
    }

    fun setThemeMode(mode: ThemeMode) = repository.setThemeMode(mode)
    fun setLanguage(lang: AppLanguage) = repository.setLanguage(lang)
    fun setVoLteWarningEnabled(enabled: Boolean) = repository.setVoLteWarningEnabled(enabled)
    fun setAutoOpenRadioInfo(enabled: Boolean) = repository.setAutoOpenRadioInfo(enabled)
    fun setScreenOffHintEnabled(enabled: Boolean) = repository.setScreenOffHintEnabled(enabled)
    fun dismissBanner() {
        statusBannerFlow.value = null
    }
    fun showToastMessage(msg: String) {
        statusBannerFlow.value = msg
    }
}
