package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.NetworkMode
import com.example.data.repository.NetLockRepository
import com.example.system.RadioInfoLauncher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

class NetLockMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: NetLockRepository
    private var loopJob: Job? = null
    private var lastScheduleMinuteKey: String? = null
    private var activeRulePackage: String? = null

    override fun onCreate() {
        super.onCreate()
        repository = NetLockRepository(applicationContext)
        ensureChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL_TIMER -> {
                repository.clearTimer()
                val prefs = repository.preferences.value
                if (!prefs.monitorEnabled && !prefs.scheduleEnabled) {
                    stopSelfSafely()
                    return START_NOT_STICKY
                }
            }
            ACTION_STOP_MONITOR -> {
                repository.setMonitorEnabled(false)
                repository.clearTimer()
                stopSelfSafely()
                return START_NOT_STICKY
            }
        }

        val notification = buildForegroundNotification(
            title = "NetLock Active",
            content = "Monitoring network timer & app switch rules",
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID_FGS,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID_FGS, notification)
        }

        if (loopJob?.isActive != true) {
            loopJob = scope.launch { runMonitorLoop() }
        }
        return START_STICKY
    }

    private suspend fun runMonitorLoop() {
        var tickCount = 0
        while (scope.isActive) {
            val prefs = repository.preferences.value
            val now = System.currentTimeMillis()
            val timerActive = prefs.timerEndTimeMs > now
            val timerJustExpired = prefs.timerEndTimeMs in 1..now

            if (timerJustExpired) {
                val revertMode = prefs.timerRevertMode
                repository.clearTimer()
                repository.setActiveTargetMode(revertMode)
                repository.logModeSwitch(
                    mode = revertMode,
                    source = "Timer",
                    note = "Timer ended — switch back to ${revertMode.radioInfoOption}",
                )
                postAlertNotification(
                    id = NOTIFICATION_ID_ALERT_TIMER,
                    title = "Timer finished • Switch to ${revertMode.titleEn}",
                    body = "Tap to open 4636 Radio Info and select \"${revertMode.radioInfoOption}\".",
                )
            }

            if (prefs.monitorEnabled && tickCount % 2 == 0) {
                checkForegroundAppRule()
            }

            if (prefs.scheduleEnabled && tickCount % 30 == 0) {
                checkSleepSchedule()
            }

            val updatedPrefs = repository.preferences.value
            val stillRunningTimer = updatedPrefs.timerEndTimeMs > System.currentTimeMillis()
            if (!stillRunningTimer && !updatedPrefs.monitorEnabled && !updatedPrefs.scheduleEnabled) {
                stopSelfSafely()
                break
            }

            val fgsTitle = if (stillRunningTimer) {
                val remSec = ((updatedPrefs.timerEndTimeMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
                val mins = remSec / 60
                val secs = remSec % 60
                "${updatedPrefs.timerMode.titleEn} Timer • %02d:%02d left".format(mins, secs)
            } else {
                "NetLock Auto-Switch Active"
            }
            val fgsBody = when {
                activeRulePackage != null -> "Rule active for foreground app"
                updatedPrefs.monitorEnabled -> "Watching selected apps for auto-switch alerts"
                updatedPrefs.scheduleEnabled -> "Sleep schedule armed"
                else -> "Tap to manage network mode"
            }
            updateForegroundNotification(fgsTitle, fgsBody)

            tickCount++
            delay(1000L)
        }
    }

    private suspend fun checkForegroundAppRule() {
        if (!RadioInfoLauncher.hasUsageStatsPermission(applicationContext)) return
        val topPkg = queryCurrentForegroundPackage() ?: return
        if (topPkg == packageName) return

        val enabledRules = repository.getEnabledAppRules()
        val matched = enabledRules.firstOrNull { it.packageName == topPkg }

        if (matched != null && activeRulePackage != matched.packageName) {
            activeRulePackage = matched.packageName
            val targetMode = NetworkMode.fromId(matched.targetModeId)
            repository.setActiveTargetMode(targetMode)
            repository.prefs.setLastMatchedApp(topPkg, matched.packageName)
            repository.logModeSwitch(
                mode = targetMode,
                source = "AppRule",
                note = "Entered ${matched.appLabel} → ${targetMode.radioInfoOption}",
            )
            postAlertNotification(
                id = NOTIFICATION_ID_ALERT_RULE,
                title = "${matched.appLabel} detected • Set ${targetMode.titleEn}",
                body = "Tap to open 4636 and pick \"${targetMode.radioInfoOption}\".",
            )
        } else if (matched == null && activeRulePackage != null) {
            val prevPkg = activeRulePackage
            activeRulePackage = null
            val previousRule = enabledRules.firstOrNull { it.packageName == prevPkg }
            val revertMode = NetworkMode.fromId(previousRule?.revertModeId ?: NetworkMode.AUTO_2G_3G_4G.id)
            repository.setActiveTargetMode(revertMode)
            repository.prefs.setLastMatchedApp(topPkg, null)
            repository.logModeSwitch(
                mode = revertMode,
                source = "AppRule",
                note = "Exited ${previousRule?.appLabel ?: prevPkg} → ${revertMode.radioInfoOption}",
            )
            postAlertNotification(
                id = NOTIFICATION_ID_ALERT_RULE,
                title = "App closed • Restore ${revertMode.titleEn}",
                body = "Tap to open 4636 and restore \"${revertMode.radioInfoOption}\".",
            )
        }
    }

    private suspend fun checkSleepSchedule() {
        val prefs = repository.preferences.value
        val cal = Calendar.getInstance()
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        val key = "$h:$m"
        if (key == lastScheduleMinuteKey) return

        if (h == prefs.scheduleStartHour && m == prefs.scheduleStartMinute) {
            lastScheduleMinuteKey = key
            val mode = prefs.scheduleNightMode
            repository.setActiveTargetMode(mode)
            repository.logModeSwitch(mode, "Schedule", "Sleep Saver → ${mode.radioInfoOption}")
            postAlertNotification(
                id = NOTIFICATION_ID_ALERT_SCHED,
                title = "Sleep Saver • Switch to ${mode.titleEn}",
                body = "Save battery overnight: open 4636 and choose \"${mode.radioInfoOption}\".",
            )
        } else if (h == prefs.scheduleEndHour && m == prefs.scheduleEndMinute) {
            lastScheduleMinuteKey = key
            val mode = prefs.scheduleDayMode
            repository.setActiveTargetMode(mode)
            repository.logModeSwitch(mode, "Schedule", "Morning Restore → ${mode.radioInfoOption}")
            postAlertNotification(
                id = NOTIFICATION_ID_ALERT_SCHED,
                title = "Morning Restore • Switch to ${mode.titleEn}",
                body = "Open 4636 and restore normal mode \"${mode.radioInfoOption}\".",
            )
        }
    }

    private fun queryCurrentForegroundPackage(): String? {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val end = System.currentTimeMillis()
        val begin = end - 60_000L
        val events = runCatching { usm.queryEvents(begin, end) }.getOrNull() ?: return null
        val event = UsageEvents.Event()
        var lastPkg: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            @Suppress("DEPRECATION")
            val isResumed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            if (isResumed) {
                lastPkg = event.packageName
            }
        }
        return lastPkg
    }

    private fun buildForegroundNotification(title: String, content: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val radioIntent = RadioInfoLauncher.buildRadioInfoIntent(this)?.first
            ?: Intent(android.provider.Settings.ACTION_NETWORK_OPERATOR_SETTINGS)
        val openRadioPending = PendingIntent.getActivity(
            this,
            11,
            radioIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopPending = PendingIntent.getService(
            this,
            12,
            Intent(this, NetLockMonitorService::class.java).setAction(ACTION_STOP_MONITOR),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_FGS)
            .setSmallIcon(R.drawable.ic_stat_netlock)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.open_radio_info), openRadioPending)
            .addAction(0, getString(R.string.action_stop_monitor), stopPending)
            .build()
    }

    private fun updateForegroundNotification(title: String, content: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify(NOTIFICATION_ID_FGS, buildForegroundNotification(title, content))
    }

    private fun postAlertNotification(id: Int, title: String, body: String) {
        if (!RadioInfoLauncher.hasNotificationPermission(this)) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val radioIntent = RadioInfoLauncher.buildRadioInfoIntent(this)?.first
            ?: Intent(android.provider.Settings.ACTION_NETWORK_OPERATOR_SETTINGS)
        val openRadioPending = PendingIntent.getActivity(
            this,
            id,
            radioIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_netlock)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openRadioPending)
            .addAction(0, getString(R.string.open_radio_info), openRadioPending)
            .build()
        nm.notify(id, notif)
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val fgsChannel = NotificationChannel(
                CHANNEL_FGS,
                getString(R.string.fgs_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.fgs_channel_desc)
            }
            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS,
                getString(R.string.alerts_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = getString(R.string.alerts_channel_desc)
            }
            nm.createNotificationChannel(fgsChannel)
            nm.createNotificationChannel(alertsChannel)
        }
    }

    private fun stopSelfSafely() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.example.netlock.START"
        const val ACTION_CANCEL_TIMER = "com.example.netlock.CANCEL_TIMER"
        const val ACTION_STOP_MONITOR = "com.example.netlock.STOP_MONITOR"

        private const val CHANNEL_FGS = "netlock_fgs_channel"
        private const val CHANNEL_ALERTS = "netlock_alerts_channel"
        private const val NOTIFICATION_ID_FGS = 4636
        private const val NOTIFICATION_ID_ALERT_TIMER = 4637
        private const val NOTIFICATION_ID_ALERT_RULE = 4638
        private const val NOTIFICATION_ID_ALERT_SCHED = 4639

        fun startOrRefresh(context: Context) {
            val intent = Intent(context, NetLockMonitorService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching { context.startForegroundService(intent) }
            } else {
                runCatching { context.startService(intent) }
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, NetLockMonitorService::class.java).setAction(ACTION_STOP_MONITOR)
            runCatching { context.startService(intent) }
        }
    }
}
