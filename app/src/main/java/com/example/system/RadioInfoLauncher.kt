package com.example.system

import android.app.AppOpsManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.example.data.model.InstalledAppItem

data class LaunchOutcome(
    val opened: Boolean,
    val destinationLabel: String,
    val usedFallback: Boolean,
)

object RadioInfoLauncher {

    fun buildRadioInfoIntent(context: Context): Pair<Intent, String>? {
        val candidates = listOf(
            Triple("com.android.phone", "com.android.phone.settings.RadioInfo", "Phone Radio Info"),
            Triple("com.android.settings", "com.android.settings.RadioInfo", "Settings Radio Info"),
            Triple("com.android.settings", "com.android.settings.TestingSettings", "Testing Menu"),
            Triple("com.android.settings", "com.android.settings.Settings\$TestingSettingsActivity", "Testing Settings"),
        )
        val pm = context.packageManager
        for ((pkg, cls, label) in candidates) {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                component = ComponentName(pkg, cls)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(pm) != null) {
                return intent to label
            }
        }
        return null
    }

    fun openRadioInfo(context: Context): LaunchOutcome {
        val resolved = buildRadioInfoIntent(context)
        if (resolved != null) {
            return runCatching {
                context.startActivity(resolved.first)
                LaunchOutcome(opened = true, destinationLabel = resolved.second, usedFallback = false)
            }.getOrElse {
                openMobileNetworkSettings(context, usedFallback = true)
            }
        }
        return openMobileNetworkSettings(context, usedFallback = true)
    }

    fun openMobileNetworkSettings(context: Context, usedFallback: Boolean = false): LaunchOutcome {
        val actions = listOf(
            Settings.ACTION_NETWORK_OPERATOR_SETTINGS to "Mobile Network Settings",
            Settings.ACTION_DATA_ROAMING_SETTINGS to "Mobile Data Settings",
            Settings.ACTION_WIRELESS_SETTINGS to "Network & Internet",
        )
        for ((action, label) in actions) {
            val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            val started = runCatching { context.startActivity(intent); true }.getOrDefault(false)
            if (started) {
                return LaunchOutcome(opened = true, destinationLabel = label, usedFallback = usedFallback)
            }
        }
        return LaunchOutcome(opened = false, destinationLabel = "Unavailable", usedFallback = true)
    }

    fun openInternetPanel(context: Context): Boolean {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIRELESS_SETTINGS)
        }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun openApnSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APN_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun openDataUsageSettings(context: Context): Boolean {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Settings.ACTION_DATA_USAGE_SETTINGS
        } else {
            Settings.ACTION_DATA_ROAMING_SETTINGS
        }
        val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun openUsageAccessSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun openAppNotificationSettings(context: Context): Boolean {
        val intent = Intent().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            } else {
                action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                data = android.net.Uri.parse("package:${context.packageName}")
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasPhoneStatePermission(context: Context): Boolean {
        return context.checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun listLaunchableApps(context: Context): List<InstalledAppItem> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val matches = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        val ownPkg = context.packageName
        return matches
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == ownPkg) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
                InstalledAppItem(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }
}
