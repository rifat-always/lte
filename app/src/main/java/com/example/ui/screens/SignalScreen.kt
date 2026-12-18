package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ModeLogEntity
import com.example.data.local.PingRecordEntity
import com.example.data.model.AppLanguage
import com.example.data.model.NetworkMode
import com.example.ui.NetLockUiState
import com.example.ui.components.NetLockFormatters
import com.example.ui.components.SectionHeader
import com.example.ui.components.SignalBarsIndicator
import com.example.ui.components.StatusPill
import com.example.ui.components.modeAccentColor

@Composable
fun SignalScreen(
    state: NetLockUiState,
    onRefreshTelemetry: () -> Unit,
    onRequestPhonePermission: () -> Unit,
    onRunPingTest: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = state.prefs.language
    val isBn = lang == AppLanguage.BN
    val telemetry = state.telemetry

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionHeader(
                title = if (isBn) "রিয়েল-টাইম সিগন্যাল ডায়াগনস্টিক" else "Live RF Diagnostics",
                trailing = {
                    IconButton(
                        onClick = onRefreshTelemetry,
                        modifier = Modifier.testTag("refresh_telemetry_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh signal info",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CellTower,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Column {
                                Text(
                                    text = telemetry.radioGeneration,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = telemetry.carrierName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            SignalBarsIndicator(level = telemetry.signalLevel)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = telemetry.signalDbm?.let { "$it dBm" } ?: "Lvl ${telemetry.signalLevel}/4",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TelemetryCell(
                            label = if (isBn) "ট্রান্সপোর্ট" else "TRANSPORT",
                            value = telemetry.transportLabel,
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryCell(
                            label = if (isBn) "সিম স্টেট" else "SIM STATE",
                            value = telemetry.simStateLabel,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TelemetryCell(
                            label = if (isBn) "রোমিং" else "ROAMING",
                            value = if (telemetry.isRoaming) "Yes" else "No",
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryCell(
                            label = if (isBn) "ইন্টারনেট" else "INTERNET",
                            value = if (telemetry.isInternetValidated) "Validated" else "Limited / Off",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (!telemetry.phonePermissionGranted) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (isBn) {
                                        "ডুয়াল-সিম ও 4G/5G টাইপ দেখতে অনুমতি দিন"
                                    } else {
                                        "Grant Phone State for Dual-SIM & exact 4G/5G type"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = onRequestPhonePermission) {
                                    Text(if (isBn) "দিন" else "Allow")
                                }
                            }
                        }
                    } else if (telemetry.simSlots.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            telemetry.simSlots.forEach { slot ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SimCard,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = "SIM ${slot.slotIndex} • ${slot.carrierName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    if (slot.isDefaultData) {
                                        StatusPill(text = "DATA", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = if (isBn) "রিয়েল ল্যাটেন্সি ও পিং টেস্ট" else "Real Latency & Ping Probe")
        }

        item {
            PingProbeCard(
                state = state,
                isBn = isBn,
                onRunPingTest = onRunPingTest,
            )
        }

        if (state.pingRecords.size >= 2) {
            item {
                PingTrendCard(
                    records = state.pingRecords.reversed(),
                    isBn = isBn,
                )
            }
        }

        item {
            SectionHeader(
                title = if (isBn) "মোড পরিবর্তনের ইতিহাস" else "Mode Switch History",
                trailing = {
                    if (state.modeLogs.isNotEmpty()) {
                        IconButton(onClick = onClearHistory) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear history",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
            )
        }

        if (state.modeLogs.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (isBn) {
                                "এখনো কোনো মোড সুইচ লগ নেই।"
                            } else {
                                "No mode switches logged yet. Tap any lock mode on Control to begin."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(state.modeLogs, key = { it.id }) { log ->
                ModeLogRow(log = log, lang = lang)
            }
        }

        item {
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun TelemetryCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PingProbeCard(
    state: NetLockUiState,
    isBn: Boolean,
    onRunPingTest: () -> Unit,
) {
    val result = state.lastPingResult
    val displayedSamples = if (state.isPinging) state.livePingSamples else result?.samplesMs.orEmpty()
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val errColor = MaterialTheme.colorScheme.error
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NetworkPing,
                        contentDescription = null,
                        tint = secondary,
                    )
                    Column {
                        Text(
                            text = if (result != null && result.reachable) "${result.avgMs} ms" else "— ms",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = result?.let {
                                if (it.reachable) "HTTPS RTT • ${it.targetHost}"
                                else it.errorMessage ?: "Offline"
                            } ?: if (isBn) "৫টি রিয়েল HTTPS প্রোব পাঠাবে" else "5 real HTTPS HEAD probes",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (result != null && !result.reachable) errColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Button(
                    onClick = onRunPingTest,
                    enabled = !state.isPinging,
                    modifier = Modifier.testTag("run_ping_test_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (state.isPinging) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Testing")
                    } else {
                        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "টেস্ট" else "Run")
                    }
                }
            }

            // 5-sample live latency bar chart
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                val slots = 5
                val gap = 14.dp.toPx()
                val barWidth = ((size.width - gap * (slots - 1)) / slots).coerceAtLeast(10f)
                val maxSample = (displayedSamples.filterNotNull().maxOrNull() ?: 250).coerceAtLeast(100)

                repeat(slots) { idx ->
                    val x = idx * (barWidth + gap)
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                    if (idx < displayedSamples.size) {
                        val ms = displayedSamples[idx]
                        if (ms == null) {
                            drawRoundRect(
                                color = errColor.copy(alpha = 0.65f),
                                topLeft = Offset(x, size.height * 0.72f),
                                size = Size(barWidth, size.height * 0.28f),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            )
                        } else {
                            val frac = (ms.toFloat() / maxSample.toFloat()).coerceIn(0.14f, 1f)
                            val bh = size.height * frac
                            val color = when {
                                ms < 80 -> primary
                                ms < 180 -> secondary
                                else -> errColor
                            }
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(x, size.height - bh),
                                size = Size(barWidth, bh),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            )
                        }
                    }
                }
            }

            if (result != null && result.reachable) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TelemetryCell("MIN", "${result.minMs} ms", Modifier.weight(1f))
                    TelemetryCell("MAX", "${result.maxMs} ms", Modifier.weight(1f))
                    TelemetryCell("JITTER", "${result.jitterMs} ms", Modifier.weight(1f))
                    TelemetryCell("LOSS", "${result.packetLossPct}%", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PingTrendCard(
    records: List<PingRecordEntity>,
    isBn: Boolean,
) {
    val lineColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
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
            ) {
                Text(
                    text = if (isBn) "সাম্প্রতিক পিং ট্রেন্ড" else "Recent Ping Trend",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${records.size} tests",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
            ) {
                val maxMs = (records.maxOfOrNull { it.avgMs } ?: 100).coerceAtLeast(50)
                val stepX = if (records.size <= 1) size.width else size.width / (records.size - 1)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, size.height * 0.5f),
                    end = Offset(size.width, size.height * 0.5f),
                    strokeWidth = 1.dp.toPx(),
                )
                val path = Path()
                records.forEachIndexed { idx, rec ->
                    val x = idx * stepX
                    val y = size.height - ((rec.avgMs.toFloat() / maxMs.toFloat()).coerceIn(0.05f, 1f) * size.height)
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = Offset(x, y))
                }
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
    }
}

@Composable
private fun ModeLogRow(
    log: ModeLogEntity,
    lang: AppLanguage,
) {
    val mode = NetworkMode.fromId(log.modeId)
    val accent = modeAccentColor(mode)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatusPill(text = mode.badge, tint = accent)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${mode.title(lang)} • ${log.source}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = log.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = NetLockFormatters.formatLogTimestamp(log.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
