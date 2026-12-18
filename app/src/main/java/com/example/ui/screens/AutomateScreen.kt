package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppRuleEntity
import com.example.data.model.AppLanguage
import com.example.data.model.InstalledAppItem
import com.example.data.model.NetworkMode
import com.example.ui.NetLockUiState
import com.example.ui.components.NetLockFormatters
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.modeAccentColor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutomateScreen(
    state: NetLockUiState,
    onStartTimer: (minutes: Int, target: NetworkMode, revert: NetworkMode) -> Unit,
    onCancelTimer: () -> Unit,
    onExtendTimer: () -> Unit,
    onToggleMonitor: (Boolean) -> Unit,
    onGrantUsageAccess: () -> Unit,
    onSaveAppRule: (InstalledAppItem, NetworkMode, NetworkMode) -> Unit,
    onToggleRule: (String, Boolean) -> Unit,
    onDeleteRule: (String) -> Unit,
    onUpdateSchedule: (Boolean, Int, Int, Int, Int, NetworkMode, NetworkMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = state.prefs.language
    val isBn = lang == AppLanguage.BN
    var showAddRuleSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionHeader(title = if (isBn) "টাইমার দিয়ে নেটওয়ার্ক লক" else "Countdown Mode Timer")
        }

        item {
            TimerControllerCard(
                remainingMs = state.remainingTimerMs,
                totalMs = state.prefs.timerDurationMs,
                activeTarget = state.prefs.timerMode,
                activeRevert = state.prefs.timerRevertMode,
                lang = lang,
                onStart = onStartTimer,
                onExtend = onExtendTimer,
                onCancel = onCancelTimer,
            )
        }

        item {
            SectionHeader(
                title = if (isBn) "অ্যাপ অনুযায়ী অটো সুইচ" else "Per-App Auto-Switch Rules",
                trailing = {
                    TextButton(
                        onClick = { showAddRuleSheet = true },
                        modifier = Modifier.testTag("add_app_rule_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBn) "রুল যোগ করুন" else "Add Rule")
                    }
                },
            )
        }

        if (!state.permissions.usageAccess) {
            item {
                UsageAccessPromptCard(
                    isBn = isBn,
                    onGrant = onGrantUsageAccess,
                )
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "অটো-সুইচ মনিটর সার্ভিস" else "Foreground App Monitor",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isBn) {
                                "সিলেক্ট করা অ্যাপ খুললে নোটিফিকেশন ও 4636 শর্টকাট দেবে"
                            } else {
                                "Alerts you with 1-tap 4636 switch when entering & exiting apps"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(
                        checked = state.prefs.monitorEnabled,
                        onCheckedChange = onToggleMonitor,
                        modifier = Modifier.testTag("monitor_toggle_switch"),
                    )
                }
            }
        }

        if (state.appRules.isEmpty()) {
            item {
                EmptyRulesCard(
                    isBn = isBn,
                    onAddRule = { showAddRuleSheet = true },
                )
            }
        } else {
            items(state.appRules, key = { it.packageName }) { rule ->
                AppRuleRow(
                    rule = rule,
                    lang = lang,
                    onToggle = { onToggleRule(rule.packageName, it) },
                    onDelete = { onDeleteRule(rule.packageName) },
                )
            }
        }

        item {
            SectionHeader(title = if (isBn) "স্লিপ সেভার শিডিউল" else "Sleep Saver Schedule")
        }

        item {
            SleepScheduleCard(
                enabled = state.prefs.scheduleEnabled,
                startHour = state.prefs.scheduleStartHour,
                startMinute = state.prefs.scheduleStartMinute,
                endHour = state.prefs.scheduleEndHour,
                endMinute = state.prefs.scheduleEndMinute,
                nightMode = state.prefs.scheduleNightMode,
                dayMode = state.prefs.scheduleDayMode,
                lang = lang,
                onUpdate = onUpdateSchedule,
            )
        }

        item {
            Spacer(Modifier.height(10.dp))
        }
    }

    if (showAddRuleSheet) {
        AddAppRuleSheet(
            installedApps = state.installedApps,
            existingPackages = state.appRules.map { it.packageName }.toSet(),
            lang = lang,
            onDismiss = { showAddRuleSheet = false },
            onSave = { app, target, revert ->
                onSaveAppRule(app, target, revert)
                showAddRuleSheet = false
            },
        )
    }
}

@Composable
private fun TimerControllerCard(
    remainingMs: Long,
    totalMs: Long,
    activeTarget: NetworkMode,
    activeRevert: NetworkMode,
    lang: AppLanguage,
    onStart: (Int, NetworkMode, NetworkMode) -> Unit,
    onExtend: () -> Unit,
    onCancel: () -> Unit,
) {
    val isBn = lang == AppLanguage.BN
    val running = remainingMs > 0L
    var selectedMinutes by remember { mutableIntStateOf(30) }
    var targetMode by remember { mutableStateOf(NetworkMode.ONLY_4G) }
    var revertMode by remember { mutableStateOf(NetworkMode.AUTO_2G_3G_4G) }
    var showCustomDialog by remember { mutableStateOf(false) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (running) {
                val safeTotal = totalMs.coerceAtLeast(1L)
                val progress = (remainingMs.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
                val ringColor = modeAccentColor(activeTarget)

                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .align(Alignment.CenterHorizontally),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 10.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = NetLockFormatters.formatCountdown(remainingMs),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${activeTarget.badge} → ${activeRevert.badge}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ringColor,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onExtend,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("+15 min")
                    }
                    Button(
                        onClick = onCancel,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("automate_cancel_timer_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "বাতিল" else "Stop")
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(15, 30, 60, 120).forEach { mins ->
                        val label = if (mins >= 60) "${mins / 60}h" else "${mins}m"
                        FilterChip(
                            selected = selectedMinutes == mins,
                            onClick = { selectedMinutes = mins },
                            label = { Text(label) },
                        )
                    }
                    FilterChip(
                        selected = selectedMinutes !in listOf(15, 30, 60, 120),
                        onClick = { showCustomDialog = true },
                        label = {
                            Text(
                                if (selectedMinutes !in listOf(15, 30, 60, 120)) "${selectedMinutes}m"
                                else if (isBn) "কাস্টম" else "Custom"
                            )
                        },
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isBn) "লক মোড" else "Lock Mode",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            NetworkMode.ONLY_4G,
                            NetworkMode.ONLY_5G,
                            NetworkMode.ONLY_3G,
                            NetworkMode.ONLY_2G,
                        ).forEach { mode ->
                            FilterChip(
                                selected = targetMode == mode,
                                onClick = { targetMode = mode },
                                label = { Text(mode.title(lang)) },
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isBn) "টাইমার শেষে ফিরবে" else "Auto-Revert To",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(NetworkMode.AUTO_2G_3G_4G, NetworkMode.AUTO_5G_ALL).forEach { mode ->
                            FilterChip(
                                selected = revertMode == mode,
                                onClick = { revertMode = mode },
                                label = { Text(mode.title(lang)) },
                            )
                        }
                    }
                }

                Button(
                    onClick = { onStart(selectedMinutes, targetMode, revertMode) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("start_timer_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryColor,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isBn) {
                            "${selectedMinutes} মিনিটের ${targetMode.titleBn} টাইমার শুরু"
                        } else {
                            "Start ${selectedMinutes}m ${targetMode.titleEn} Timer"
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }

    if (showCustomDialog) {
        var sliderVal by remember { mutableFloatStateOf(selectedMinutes.toFloat().coerceIn(5f, 240f)) }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text(if (isBn) "কাস্টম সময় নির্বাচন" else "Custom Duration") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${sliderVal.roundToInt()} min",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Slider(
                        value = sliderVal,
                        onValueChange = { sliderVal = it },
                        valueRange = 5f..240f,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    selectedMinutes = sliderVal.roundToInt()
                    showCustomDialog = false
                }) {
                    Text(if (isBn) "ঠিক আছে" else "Set")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }
}

@Composable
private fun UsageAccessPromptCard(
    isBn: Boolean,
    onGrant: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBn) "Usage Access অনুমতি প্রয়োজন" else "Usage Access Needed",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (isBn) {
                        "কোন অ্যাপ খোলা আছে তা বুঝতে অনুমতি দিন।"
                    } else {
                        "Required to detect when a selected app opens or closes."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onGrant) {
                Text(if (isBn) "অনুমতি দিন" else "Grant")
            }
        }
    }
}

@Composable
private fun EmptyRulesCard(
    isBn: Boolean,
    onAddRule: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = if (isBn) "কোনো অ্যাপ রুল যোগ করা হয়নি" else "No App Rules Yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (isBn) {
                    "গেম বা ভিডিও অ্যাপ বেছে নিন—ঢুকলে Only 4G আর বের হলে 2G-3G-4G।"
                } else {
                    "Pick games or streaming apps to trigger Only 4G on open and revert to 2G-3G-4G on exit."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            OutlinedButton(onClick = onAddRule, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isBn) "প্রথম রুল যোগ করুন" else "Add First Rule")
            }
        }
    }
}

@Composable
private fun AppRuleRow(
    rule: AppRuleEntity,
    lang: AppLanguage,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val target = NetworkMode.fromId(rule.targetModeId)
    val revert = NetworkMode.fromId(rule.revertModeId)
    val accent = modeAccentColor(target)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppPackageBadge(packageName = rule.packageName, label = rule.appLabel)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = rule.appLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(text = target.title(lang), tint = accent)
                    Text(
                        text = "→ ${revert.badge}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Switch(checked = rule.enabled, onCheckedChange = onToggle)
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete rule for ${rule.appLabel}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SleepScheduleCard(
    enabled: Boolean,
    startHour: Int,
    startMinute: Int,
    endHour: Int,
    endMinute: Int,
    nightMode: NetworkMode,
    dayMode: NetworkMode,
    lang: AppLanguage,
    onUpdate: (Boolean, Int, Int, Int, Int, NetworkMode, NetworkMode) -> Unit,
) {
    val isBn = lang == AppLanguage.BN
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = if (isBn) "রাতের ব্যাটারি সেভার" else "Overnight Battery Saver",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${NetLockFormatters.formatTimeOfDay(startHour, startMinute)} → ${NetLockFormatters.formatTimeOfDay(endHour, endMinute)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = {
                        onUpdate(it, startHour, startMinute, endHour, endMinute, nightMode, dayMode)
                    },
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val presets = listOf(
                    Triple(23, 30, "23:30–07:00") to Pair(7, 0),
                    Triple(0, 0, "00:00–06:30") to Pair(6, 30),
                    Triple(22, 0, "22:00–07:00") to Pair(7, 0),
                )
                presets.forEach { (start, end) ->
                    val isSelected = startHour == start.first && startMinute == start.second &&
                        endHour == end.first && endMinute == end.second
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onUpdate(enabled, start.first, start.second, end.first, end.second, nightMode, dayMode)
                        },
                        label = { Text(start.third) },
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = if (isBn) "রাতের মোড:" else "Night:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                listOf(NetworkMode.ONLY_2G, NetworkMode.ONLY_3G).forEach { mode ->
                    FilterChip(
                        selected = nightMode == mode,
                        onClick = {
                            onUpdate(enabled, startHour, startMinute, endHour, endMinute, mode, dayMode)
                        },
                        label = { Text(mode.title(lang)) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAppRuleSheet(
    installedApps: List<InstalledAppItem>,
    existingPackages: Set<String>,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (InstalledAppItem, NetworkMode, NetworkMode) -> Unit,
) {
    val isBn = lang == AppLanguage.BN
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    var selectedApp by remember { mutableStateOf<InstalledAppItem?>(null) }
    var targetMode by remember { mutableStateOf(NetworkMode.ONLY_4G) }
    var revertMode by remember { mutableStateOf(NetworkMode.AUTO_2G_3G_4G) }

    val filtered = remember(installedApps, search) {
        val q = search.trim().lowercase()
        installedApps.filter {
            q.isEmpty() || it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (isBn) "নতুন অ্যাপ রুল যোগ করুন" else "Add App Auto-Switch Rule",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(if (isBn) "অ্যাপ খুঁজুন…" else "Search installed apps…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(NetworkMode.ONLY_4G, NetworkMode.ONLY_5G, NetworkMode.ONLY_3G, NetworkMode.ONLY_2G).forEach { mode ->
                    FilterChip(
                        selected = targetMode == mode,
                        onClick = { targetMode = mode },
                        label = { Text("On Open: ${mode.badge}") },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(NetworkMode.AUTO_2G_3G_4G, NetworkMode.AUTO_5G_ALL).forEach { mode ->
                    FilterChip(
                        selected = revertMode == mode,
                        onClick = { revertMode = mode },
                        label = { Text("On Exit: ${mode.badge}") },
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (filtered.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (isBn) "কোনো অ্যাপ পাওয়া যায়নি" else "No matching apps found",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.packageName }) { app ->
                        val isSelected = selectedApp?.packageName == app.packageName
                        val hasRule = app.packageName in existingPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable { selectedApp = app }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AppPackageBadge(packageName = app.packageName, label = app.label)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (hasRule) {
                                StatusPill(text = "SAVED", tint = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val chosen = selectedApp ?: return@Button
                    onSave(chosen, targetMode, revertMode)
                },
                enabled = selectedApp != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(if (isBn) "রুল সেভ করুন" else "Save Rule")
            }
        }
    }
}

@Composable
private fun AppPackageBadge(
    packageName: String,
    label: String,
) {
    val context = LocalContext.current
    val iconBitmap = remember(packageName) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawable.toSafeImageBitmap(sizePx = 96)
        }.getOrNull()
    }
    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap,
            contentDescription = label,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp)),
        )
    } else {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label.firstOrNull()?.uppercaseChar()?.toString() ?: "A",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun Drawable.toSafeImageBitmap(sizePx: Int): ImageBitmap {
    if (this is BitmapDrawable && bitmap != null) {
        return bitmap.asImageBitmap()
    }
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bmp.asImageBitmap()
}
