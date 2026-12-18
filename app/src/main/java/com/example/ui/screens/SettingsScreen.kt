package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SettingsInputAntenna
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.NetworkMode
import com.example.system.RadioInfoLauncher
import com.example.ui.NetLockUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.modeAccentColor
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    state: NetLockUiState,
    onRequestPhonePermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onToggleVoLteWarning: (Boolean) -> Unit,
    onToggleAutoOpen4636: (Boolean) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lang = state.prefs.language
    val isBn = lang == AppLanguage.BN

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionHeader(title = if (isBn) "পারমিশন চেকলিস্ট" else "Permissions Checklist")
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PermissionRow(
                        icon = Icons.Rounded.PhoneAndroid,
                        title = if (isBn) "Usage Access (অ্যাপ ডিটেকশন)" else "Usage Access (App Watch)",
                        subtitle = if (isBn) "সিলেক্ট করা অ্যাপ খুললে শনাক্ত করবে" else "Detects selected apps for auto-switch alerts",
                        granted = state.permissions.usageAccess,
                        onClick = { RadioInfoLauncher.openUsageAccessSettings(context) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    PermissionRow(
                        icon = Icons.Rounded.SimCard,
                        title = if (isBn) "Phone State (সিম ও নেটওয়ার্ক)" else "Phone State (SIM & Radio)",
                        subtitle = if (isBn) "ডুয়াল-সিম ও 4G/5G টাইপ পড়বে" else "Reads Dual-SIM info & exact network generation",
                        granted = state.permissions.phoneState,
                        onClick = onRequestPhonePermission,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    PermissionRow(
                        icon = Icons.Rounded.Notifications,
                        title = if (isBn) "Notifications (টাইমার ও অ্যালার্ট)" else "Notifications (Timer & Alerts)",
                        subtitle = if (isBn) "টাইমার শেষ হলে সুইচ অ্যালার্ট দেখাবে" else "Shows countdown & 1-tap 4636 switch alerts",
                        granted = state.permissions.notifications,
                        onClick = {
                            if (state.permissions.notifications) {
                                RadioInfoLauncher.openAppNotificationSettings(context)
                            } else {
                                onRequestNotificationPermission()
                            }
                        },
                    )
                }
            }
        }

        item {
            SectionHeader(title = if (isBn) "4636 হিডেন মেনু গাইড" else "4636 Radio Info Cheat Sheet")
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    NetworkMode.entries.forEachIndexed { idx, mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatusPill(text = mode.badge, tint = modeAccentColor(mode))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.title(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = mode.radioInfoOption,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    RadioInfoLauncher.copyToClipboard(context, mode.titleEn, mode.radioInfoOption)
                                    onShowMessage("Copied \"${mode.radioInfoOption}\"")
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy ${mode.radioInfoOption}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (idx < NetworkMode.entries.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (isBn) {
                            "অ্যান্ড্রয়েড সিকিউরিটির কারণে থার্ড-পার্টি অ্যাপ সরাসরি মোড বদলাতে পারে না। NetLock এক ট্যাপে আসল 4636 Radio Info মেনু খুলে দেয় এবং টাইমার ও অ্যাপ রুলের মাধ্যমে সঠিক সময়ে মনে করিয়ে দেয়।"
                        } else {
                            "Android restricts non-system apps from changing cellular bands silently. NetLock opens the real 4636 Radio Info screen in one tap, copies the exact option, and alerts you via timers and per-app rules."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        item {
            SectionHeader(title = if (isBn) "পছন্দ ও থিম" else "Preferences & Display")
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "VoLTE কল সতর্কতা" else "VoLTE Call-Drop Warning",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = if (isBn) "Only 4G/5G মোডে কল রিমাইন্ডার দেখাবে" else "Warns when locked mode may block legacy calls",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.prefs.voLteWarningEnabled,
                            onCheckedChange = onToggleVoLteWarning,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "মোডে ট্যাপ করলে 4636 খুলবে" else "Auto-Open 4636 on Tap",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = if (isBn) "বন্ধ থাকলে শুধু প্রোফাইল ও কপি সেট হবে" else "When off, only sets profile & copies string",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.prefs.autoOpenRadioInfo,
                            onCheckedChange = onToggleAutoOpen4636,
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(if (isBn) "থিম" else "Theme", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.DARK to "Dark",
                            ThemeMode.LIGHT to "Light",
                            ThemeMode.SYSTEM to "System",
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = state.prefs.themeMode == mode,
                                onClick = { onSelectTheme(mode) },
                                label = { Text(label) },
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                        Text(if (isBn) "ভাষা" else "Language", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { option ->
                            FilterChip(
                                selected = lang == option,
                                onClick = { onSelectLanguage(option) },
                                label = { Text(option.displayLabel) },
                                modifier = Modifier.testTag("lang_chip_${option.code}"),
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = if (isBn) "সিস্টেম নেটওয়ার্ক শর্টকাট" else "System Network Shortcuts")
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ShortcutRow(Icons.Rounded.Tune, if (isBn) "4636 রেডিও ইনফো" else "4636 Radio Info") {
                        RadioInfoLauncher.openRadioInfo(context)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ShortcutRow(Icons.Rounded.SettingsInputAntenna, if (isBn) "মোবাইল নেটওয়ার্ক সেটিংস" else "Mobile Network Settings") {
                        RadioInfoLauncher.openMobileNetworkSettings(context)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ShortcutRow(Icons.Rounded.Wifi, if (isBn) "ইন্টারনেট প্যানেল" else "Internet Connectivity Panel") {
                        RadioInfoLauncher.openInternetPanel(context)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ShortcutRow(Icons.Rounded.DataUsage, if (isBn) "ডেটা ইউসেজ" else "Data Usage") {
                        RadioInfoLauncher.openDataUsageSettings(context)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ShortcutRow(Icons.Rounded.SimCard, if (isBn) "APN সেটিংস" else "APN Settings") {
                        RadioInfoLauncher.openApnSettings(context)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (granted) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Granted",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        } else {
            StatusPill(text = "GRANT", tint = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun ShortcutRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "Open $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}
