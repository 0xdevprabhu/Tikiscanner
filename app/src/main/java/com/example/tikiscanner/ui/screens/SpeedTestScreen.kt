package com.example.tikiscanner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tikiscanner.data.local.SpeedTestResultEntity
import com.example.tikiscanner.data.model.LiveTelemetryState
import com.example.tikiscanner.data.model.SpeedTestPhase
import com.example.tikiscanner.data.model.SpeedTestState
import com.example.tikiscanner.ui.components.AnimatedSpeedometer
import com.example.tikiscanner.ui.components.GlassSurface
import com.example.tikiscanner.ui.components.PremiumButton
import com.example.tikiscanner.ui.components.PremiumButtonStyle
import com.example.tikiscanner.ui.theme.TikiColors
import com.example.tikiscanner.ui.theme.TikiTextStyles
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SpeedTestScreen(
    speedTestState: SpeedTestState,
    telemetry: LiveTelemetryState,
    history: List<SpeedTestResultEntity>,
    onStartTest: () -> Unit,
    onCancelTest: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TikiColors.current
    val isRunning = speedTestState.phase == SpeedTestPhase.PING ||
        speedTestState.phase == SpeedTestPhase.DOWNLOAD ||
        speedTestState.phase == SpeedTestPhase.UPLOAD

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.deepMidnight)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .then(
                                if (palette.isLight) Modifier.shadow(6.dp, CircleShape, ambientColor = palette.cardShadow)
                                else Modifier
                            )
                            .clip(CircleShape)
                            .background(palette.secondaryBackground)
                            .border(0.85.dp, palette.glassBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.textPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "THROUGHPUT BENCHMARK",
                            style = TikiTextStyles.TechLabel.copy(color = palette.signalStrong)
                        )
                        Text(
                            text = "Speed Test",
                            style = MaterialTheme.typography.headlineLarge.copy(color = palette.textPrimary)
                        )
                    }
                }

                Text(
                    text = telemetry.primarySourceLabel,
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }

        item(key = "speedometer") {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedSpeedometer(
                    mbps = speedTestState.currentMbps,
                    phase = speedTestState.phase,
                    progress = speedTestState.progress
                )
            }
        }

        if (speedTestState.phase == SpeedTestPhase.ERROR && speedTestState.errorMessage != null) {
            item(key = "error") {
                GlassSurface(accentTint = palette.signalWeak, elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = speedTestState.errorMessage,
                        color = palette.signalWeak,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        item(key = "metric_triad") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpeedMetricPill(
                    label = "PING",
                    value = speedTestState.pingMs?.let { "$it ms" } ?: "--",
                    sub = speedTestState.jitterMs?.let { "Jitter $it ms" } ?: "TCP RTT",
                    icon = Icons.Rounded.NetworkPing,
                    accent = palette.softPurple,
                    modifier = Modifier.weight(1f)
                )
                SpeedMetricPill(
                    label = "DOWNLOAD",
                    value = speedTestState.downloadMbps?.let {
                        String.format(Locale.US, "%.1f", it)
                    } ?: "--",
                    sub = "Mbps",
                    icon = Icons.Rounded.ArrowDownward,
                    accent = palette.electricCyan,
                    modifier = Modifier.weight(1f)
                )
                SpeedMetricPill(
                    label = "UPLOAD",
                    value = speedTestState.uploadMbps?.let {
                        String.format(Locale.US, "%.1f", it)
                    } ?: "--",
                    sub = "Mbps",
                    icon = Icons.Rounded.ArrowUpward,
                    accent = palette.signalStrong,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "action_btn") {
            PremiumButton(
                text = if (isRunning) "Stop Test" else "Run Live Speed Test",
                icon = if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                style = if (isRunning) PremiumButtonStyle.DANGER else PremiumButtonStyle.PRIMARY,
                onClick = if (isRunning) onCancelTest else onStartTest,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "history_title") {
            Text(
                text = "PREVIOUS BENCHMARKS",
                style = TikiTextStyles.TechLabel.copy(color = palette.textMuted)
            )
        }

        if (history.isEmpty()) {
            item(key = "history_empty") {
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No completed speed tests saved yet. Run a live benchmark to record actual throughput.",
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(history, key = { it.id }) { result ->
                SpeedHistoryRow(result)
            }
        }
    }
}

@Composable
private fun SpeedMetricPill(
    label: String,
    value: String,
    sub: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = TikiColors.current
    GlassSurface(
        accentTint = accent.copy(alpha = 0.55f),
        elevated = true,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = label,
                    style = TikiTextStyles.TechLabel.copy(color = palette.textMuted, fontSize = 9.sp)
                )
            }
            Text(
                text = value,
                style = TikiTextStyles.MetricMedium.copy(color = palette.textPrimary),
                maxLines = 1
            )
            Text(
                text = sub,
                color = palette.textSecondary,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SpeedHistoryRow(result: SpeedTestResultEntity) {
    val palette = TikiColors.current
    val dateText = remember(result.timestamp) {
        SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(result.timestamp))
    }
    GlassSurface(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.networkName,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1
                )
                Text(
                    text = "$dateText · ${result.pingMs} ms ping",
                    color = palette.textSecondary,
                    fontSize = 11.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = String.format(Locale.US, "↓ %.1f", result.downloadMbps),
                        style = TikiTextStyles.MetricMedium.copy(
                            color = palette.electricCyan,
                            fontSize = 14.sp
                        )
                    )
                    Text(text = "Mbps", color = palette.textMuted, fontSize = 9.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = String.format(Locale.US, "↑ %.1f", result.uploadMbps),
                        style = TikiTextStyles.MetricMedium.copy(
                            color = palette.signalStrong,
                            fontSize = 14.sp
                        )
                    )
                    Text(text = "Mbps", color = palette.textMuted, fontSize = 9.sp)
                }
            }
        }
    }
}
