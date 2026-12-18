package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.NetworkMode
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class NetLockPreferences(
    val activeTargetMode: NetworkMode = NetworkMode.AUTO_2G_3G_4G,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val language: AppLanguage = AppLanguage.EN,
    val voLteWarningEnabled: Boolean = true,
    val autoOpenRadioInfo: Boolean = true,
    val monitorEnabled: Boolean = false,
    val screenOffHintEnabled: Boolean = true,
    val timerEndTimeMs: Long = 0L,
    val timerDurationMs: Long = 0L,
    val timerMode: NetworkMode = NetworkMode.ONLY_4G,
    val timerRevertMode: NetworkMode = NetworkMode.AUTO_2G_3G_4G,
    val scheduleEnabled: Boolean = false,
    val scheduleStartHour: Int = 23,
    val scheduleStartMinute: Int = 30,
    val scheduleEndHour: Int = 7,
    val scheduleEndMinute: Int = 0,
    val scheduleNightMode: NetworkMode = NetworkMode.ONLY_2G,
    val scheduleDayMode: NetworkMode = NetworkMode.AUTO_2G_3G_4G,
    val lastDetectedForegroundApp: String? = null,
    val lastMatchedRulePackage: String? = null,
)

class PreferencesStore private constructor(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("netlock_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadFromPrefs())
    val state: StateFlow<NetLockPreferences> = _state.asStateFlow()

    private fun loadFromPrefs(): NetLockPreferences {
        return NetLockPreferences(
            activeTargetMode = NetworkMode.fromId(prefs.getString(KEY_ACTIVE_MODE, null)),
            themeMode = runCatching {
                ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.DARK.name) ?: ThemeMode.DARK.name)
            }.getOrDefault(ThemeMode.DARK),
            language = if (prefs.getString(KEY_LANG, "en") == "bn") AppLanguage.BN else AppLanguage.EN,
            voLteWarningEnabled = prefs.getBoolean(KEY_VOLTE_WARN, true),
            autoOpenRadioInfo = prefs.getBoolean(KEY_AUTO_OPEN_4636, true),
            monitorEnabled = prefs.getBoolean(KEY_MONITOR_ENABLED, false),
            screenOffHintEnabled = prefs.getBoolean(KEY_SCREEN_OFF_HINT, true),
            timerEndTimeMs = prefs.getLong(KEY_TIMER_END, 0L),
            timerDurationMs = prefs.getLong(KEY_TIMER_DUR, 0L),
            timerMode = NetworkMode.fromId(prefs.getString(KEY_TIMER_MODE, NetworkMode.ONLY_4G.id)),
            timerRevertMode = NetworkMode.fromId(prefs.getString(KEY_TIMER_REVERT, NetworkMode.AUTO_2G_3G_4G.id)),
            scheduleEnabled = prefs.getBoolean(KEY_SCHED_ENABLED, false),
            scheduleStartHour = prefs.getInt(KEY_SCHED_START_H, 23),
            scheduleStartMinute = prefs.getInt(KEY_SCHED_START_M, 30),
            scheduleEndHour = prefs.getInt(KEY_SCHED_END_H, 7),
            scheduleEndMinute = prefs.getInt(KEY_SCHED_END_M, 0),
            scheduleNightMode = NetworkMode.fromId(prefs.getString(KEY_SCHED_NIGHT, NetworkMode.ONLY_2G.id)),
            scheduleDayMode = NetworkMode.fromId(prefs.getString(KEY_SCHED_DAY, NetworkMode.AUTO_2G_3G_4G.id)),
            lastDetectedForegroundApp = prefs.getString(KEY_LAST_APP, null),
            lastMatchedRulePackage = prefs.getString(KEY_LAST_RULE_PKG, null),
        )
    }

    private fun update(block: SharedPreferences.Editor.() -> Unit, transform: (NetLockPreferences) -> NetLockPreferences) {
        prefs.edit().apply(block).apply()
        _state.update(transform)
    }

    fun setActiveTargetMode(mode: NetworkMode) = update(
        block = { putString(KEY_ACTIVE_MODE, mode.id) },
        transform = { it.copy(activeTargetMode = mode) },
    )

    fun setThemeMode(theme: ThemeMode) = update(
        block = { putString(KEY_THEME, theme.name) },
        transform = { it.copy(themeMode = theme) },
    )

    fun setLanguage(lang: AppLanguage) = update(
        block = { putString(KEY_LANG, lang.code) },
        transform = { it.copy(language = lang) },
    )

    fun setVoLteWarningEnabled(enabled: Boolean) = update(
        block = { putBoolean(KEY_VOLTE_WARN, enabled) },
        transform = { it.copy(voLteWarningEnabled = enabled) },
    )

    fun setAutoOpenRadioInfo(enabled: Boolean) = update(
        block = { putBoolean(KEY_AUTO_OPEN_4636, enabled) },
        transform = { it.copy(autoOpenRadioInfo = enabled) },
    )

    fun setScreenOffHintEnabled(enabled: Boolean) = update(
        block = { putBoolean(KEY_SCREEN_OFF_HINT, enabled) },
        transform = { it.copy(screenOffHintEnabled = enabled) },
    )

    fun setMonitorEnabled(enabled: Boolean) = update(
        block = { putBoolean(KEY_MONITOR_ENABLED, enabled) },
        transform = { it.copy(monitorEnabled = enabled) },
    )

    fun setTimer(endTimeMs: Long, durationMs: Long, targetMode: NetworkMode, revertMode: NetworkMode) = update(
        block = {
            putLong(KEY_TIMER_END, endTimeMs)
            putLong(KEY_TIMER_DUR, durationMs)
            putString(KEY_TIMER_MODE, targetMode.id)
            putString(KEY_TIMER_REVERT, revertMode.id)
        },
        transform = {
            it.copy(
                timerEndTimeMs = endTimeMs,
                timerDurationMs = durationMs,
                timerMode = targetMode,
                timerRevertMode = revertMode,
            )
        },
    )

    fun clearTimer() = update(
        block = {
            putLong(KEY_TIMER_END, 0L)
            putLong(KEY_TIMER_DUR, 0L)
        },
        transform = { it.copy(timerEndTimeMs = 0L, timerDurationMs = 0L) },
    )

    fun setSchedule(
        enabled: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        nightMode: NetworkMode,
        dayMode: NetworkMode,
    ) = update(
        block = {
            putBoolean(KEY_SCHED_ENABLED, enabled)
            putInt(KEY_SCHED_START_H, startHour)
            putInt(KEY_SCHED_START_M, startMinute)
            putInt(KEY_SCHED_END_H, endHour)
            putInt(KEY_SCHED_END_M, endMinute)
            putString(KEY_SCHED_NIGHT, nightMode.id)
            putString(KEY_SCHED_DAY, dayMode.id)
        },
        transform = {
            it.copy(
                scheduleEnabled = enabled,
                scheduleStartHour = startHour,
                scheduleStartMinute = startMinute,
                scheduleEndHour = endHour,
                scheduleEndMinute = endMinute,
                scheduleNightMode = nightMode,
                scheduleDayMode = dayMode,
            )
        },
    )

    fun setLastMatchedApp(appPkg: String?, rulePkg: String?) = update(
        block = {
            putString(KEY_LAST_APP, appPkg)
            putString(KEY_LAST_RULE_PKG, rulePkg)
        },
        transform = { it.copy(lastDetectedForegroundApp = appPkg, lastMatchedRulePackage = rulePkg) },
    )

    companion object {
        private const val KEY_ACTIVE_MODE = "active_mode"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_LANG = "app_lang"
        private const val KEY_VOLTE_WARN = "volte_warn"
        private const val KEY_AUTO_OPEN_4636 = "auto_open_4636"
        private const val KEY_MONITOR_ENABLED = "monitor_enabled"
        private const val KEY_SCREEN_OFF_HINT = "screen_off_hint"
        private const val KEY_TIMER_END = "timer_end"
        private const val KEY_TIMER_DUR = "timer_dur"
        private const val KEY_TIMER_MODE = "timer_mode"
        private const val KEY_TIMER_REVERT = "timer_revert"
        private const val KEY_SCHED_ENABLED = "sched_enabled"
        private const val KEY_SCHED_START_H = "sched_start_h"
        private const val KEY_SCHED_START_M = "sched_start_m"
        private const val KEY_SCHED_END_H = "sched_end_h"
        private const val KEY_SCHED_END_M = "sched_end_m"
        private const val KEY_SCHED_NIGHT = "sched_night"
        private const val KEY_SCHED_DAY = "sched_day"
        private const val KEY_LAST_APP = "last_app"
        private const val KEY_LAST_RULE_PKG = "last_rule_pkg"

        @Volatile
        private var instance: PreferencesStore? = null

        fun getInstance(context: Context): PreferencesStore {
            return instance ?: synchronized(this) {
                instance ?: PreferencesStore(context).also { instance = it }
            }
        }
    }
}
