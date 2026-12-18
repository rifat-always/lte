package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignalCellular4Bar
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.NetworkMode
import com.example.ui.NetLockUiState
import com.example.ui.components.NetLockFormatters
import com.example.ui.components.SectionHeader
import com.example.ui.components.SignalBarsIndicator
import com.example.ui.components.StatusPill
import com.example.ui.components.modeAccentColor

@Composable
fun ControlScreen(
    state: NetLockUiState,
    onSelectMode: (NetworkMode) -> Unit,
    onOpenRadioInfo: () -> Unit,
    onResetAuto: () -> Unit,
    onExtendTimer: () -> Unit,
    onCancelTimer: () -> Unit,
    onJumpToPing: () -> Unit,
    onJumpToAutomate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = state.prefs.language
    val activeMode = state.prefs.activeTargetMode
    val isBn = lang == AppLanguage.BN
    val timerActive = state.remainingTimerMs > 0L

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            HeroTelemetryCard(
                state = state,
                activeMode = activeMode,
                isBn = isBn,
            )
        }

        item {
            AnimatedVisibility(visible = timerActive) {
                ActiveTimerStrip(
                    timerMode = state.prefs.timerMode,
                    revertMode = state.prefs.timerRevertMode,
                    remainingMs = state.remainingTimerMs,
                    totalMs = state.prefs.timerDurationMs.coerceAtLeast(1L),
                    isBn = isBn,
                    onExtend = onExtendTimer,
                    onCancel = onCancelTimer,
                )
            }
        }

        item {
            AnimatedVisibility(
                visible = state.prefs.voLteWarningEnabled && activeMode.hasCallDropRisk,
            ) {
                VoLteWarningCard(
                    mode = activeMode,
                    isBn = isBn,
                    onResetAuto = onResetAuto,
                )
            }
        }

        item {
            SectionHeader(
                title = if (isBn) "নেটওয়ার্ক মোড লক" else "Network Lock Modes",
                trailing = {
                    StatusPill(
                        text = if (state.prefs.autoOpenRadioInfo) {
                            if (isBn) "অটো 4636" else "AUTO 4636"
                        } else {
                            if (isBn) "শুধু কপি" else "COPY ONLY"
                        },
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                },
            )
        }

        item {
            val modes = NetworkMode.entries
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                modes.chunked(2).forEach { rowModes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowModes.forEach { mode ->
                            ModeLockTile(
                                mode = mode,
                                selected = mode == activeMode,
                                lang = lang,
                                onClick = { onSelectMode(mode) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onOpenRadioInfo,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("open_radio_info_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isBn) "4636 রেডিও ইনফো খুলুন" else "Open 4636 Radio Info",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onResetAuto,
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("reset_auto_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset to 2G-3G-4G Auto",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isBn) "অটো" else "Auto",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        item {
            SectionHeader(title = if (isBn) "দ্রুত টুলস" else "Quick Utilities")
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickUtilityCard(
                    icon = Icons.Rounded.Speed,
                    title = if (isBn) "পিং টেস্ট" else "Ping Test",
                    subtitle = state.lastPingResult?.let {
                        if (it.reachable) "${it.avgMs} ms avg" else "Offline"
                    } ?: if (isBn) "রিয়েল ল্যাটেন্সি দেখুন" else "Measure real RTT",
                    accent = MaterialTheme.colorScheme.secondary,
                    onClick = onJumpToPing,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_ping_card"),
                )
                QuickUtilityCard(
                    icon = Icons.Rounded.BatterySaver,
                    title = if (isBn) "অ্যাপ রুল ও টাইমার" else "Rules & Timer",
                    subtitle = if (state.appRules.isNotEmpty()) {
                        "${state.appRules.count { it.enabled }} active rules"
                    } else {
                        if (isBn) "অটো সুইচ সেট করুন" else "Set auto-switch"
                    },
                    accent = MaterialTheme.colorScheme.tertiary,
                    onClick = onJumpToAutomate,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_rules_card"),
                )
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun HeroTelemetryCard(
    state: NetLockUiState,
    activeMode: NetworkMode,
    isBn: Boolean,
) {
    val accent = modeAccentColor(activeMode)
    val telemetry = state.telemetry
    val surfaceColor = MaterialTheme.colorScheme.surface

    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        surfaceColor,
                        accent.copy(alpha = 0.14f),
                        surfaceColor,
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    )
                ),
                shape = RoundedCornerShape(24.dp),
            ),
    ) {
        // Atmospheric pulsing RF concentric arcs
        Canvas(
            modifier = Modifier
                .matchParentSize(),
        ) {
            val center = Offset(size.width * 0.86f, size.height * 0.36f)
            val maxR = size.height * 1.15f
            for (i in 0..2) {
                val progress = ((pulse + i / 3f) % 1f)
                val radius = maxR * (0.2f + 0.8f * progress)
                val alpha = (1f - progress) * 0.22f
                drawCircle(
                    color = accent.copy(alpha = alpha),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                    center = center,
                    radius = maxR * 0.55f,
                ),
                radius = maxR * 0.55f,
                center = center,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusPill(
                    text = if (isBn) "টার্গেট প্রোফাইল" else "TARGET PROFILE",
                    tint = accent,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (telemetry.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.SignalCellularAlt,
                        contentDescription = telemetry.transportLabel,
                        tint = if (telemetry.isInternetValidated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = telemetry.radioBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = activeMode.title(state.prefs.language),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "4636 → ${activeMode.radioInfoOption}",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    SignalBarsIndicator(
                        level = telemetry.signalLevel,
                        activeColor = accent,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = telemetry.signalDbm?.let { "$it dBm" } ?: telemetry.transportLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SimCard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = telemetry.carrierName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = telemetry.radioGeneration,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun ActiveTimerStrip(
    timerMode: NetworkMode,
    revertMode: NetworkMode,
    remainingMs: Long,
    totalMs: Long,
    isBn: Boolean,
    onExtend: () -> Unit,
    onCancel: () -> Unit,
) {
    val progress = (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = if (isBn) "${timerMode.titleBn} টাইমার চলছে" else "${timerMode.titleEn} timer active",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isBn) "শেষ হলে → ${revertMode.titleBn}" else "Reverts to ${revertMode.titleEn}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = NetLockFormatters.formatCountdown(remainingMs),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onExtend,
                    modifier = Modifier.testTag("extend_timer_button"),
                ) {
                    Text("+15m")
                }
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("cancel_timer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel timer",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun VoLteWarningCard(
    mode: NetworkMode,
    isBn: Boolean,
    onResetAuto: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = "Call warning",
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBn) "ভয়েস কল সতর্কতা" else "Voice Call Reminder",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (isBn) {
                        "${mode.titleBn} মোডে VoLTE না থাকলে সাধারণ কল নাও আসতে পারে।"
                    } else {
                        "${mode.titleEn} may block non-VoLTE calls until reverted to 2G-3G-4G."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onResetAuto) {
                Text(
                    text = if (isBn) "রিসেট" else "Reset",
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun ModeLockTile(
    mode: NetworkMode,
    selected: Boolean,
    lang: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = modeAccentColor(mode)
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        label = "tile_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
        label = "tile_border",
    )
    val icon: ImageVector = when (mode) {
        NetworkMode.ONLY_4G -> Icons.Rounded.SignalCellular4Bar
        NetworkMode.ONLY_5G -> Icons.Rounded.NetworkCheck
        NetworkMode.ONLY_3G -> Icons.Rounded.SignalCellularAlt
        NetworkMode.ONLY_2G -> Icons.Rounded.BatterySaver
        NetworkMode.AUTO_2G_3G_4G -> Icons.Rounded.AutoMode
        NetworkMode.AUTO_5G_ALL -> Icons.Rounded.Tune
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("mode_tile_${mode.id.lowercase()}"),
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = mode.titleEn,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                }

                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Active mode",
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Text(
                        text = mode.badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = mode.title(lang),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = mode.radioInfoOption,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickUtilityCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
