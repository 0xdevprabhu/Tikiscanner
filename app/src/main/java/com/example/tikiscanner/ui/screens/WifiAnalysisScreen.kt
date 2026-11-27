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
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tikiscanner.data.model.LiveTelemetryState
import com.example.tikiscanner.data.model.SignalMath
import com.example.tikiscanner.data.model.WifiNeighbor
import com.example.tikiscanner.ui.components.GlassSurface
import com.example.tikiscanner.ui.components.LiveSignalWaveform
import com.example.tikiscanner.ui.components.PremiumButton
import com.example.tikiscanner.ui.theme.TikiColors
import com.example.tikiscanner.ui.theme.TikiTextStyles

@Composable
fun WifiAnalysisScreen(
    telemetry: LiveTelemetryState,
    onBack: () -> Unit,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TikiColors.current
    val wifi = telemetry.wifi
    val tier = SignalMath.tierForDbm(wifi.rssiDbm, isCellular = false)
    val tierColor = tier.themedColor()
    val history = telemetry.rssiHistory
    val minRssi = history.minOrNull()
    val maxRssi = history.maxOrNull()
    val avgRssi = if (history.isNotEmpty()) history.average().toInt() else null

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
                        text = "SPECTRUM ANALYZER",
                        style = TikiTextStyles.TechLabel.copy(color = palette.electricCyan)
                    )
                    Text(
                        text = "Wi-Fi Analysis",
                        style = MaterialTheme.typography.headlineLarge.copy(color = palette.textPrimary)
                    )
                }
            }
        }

        if (wifi.isLocationRequiredForSsid) {
            item(key = "perm_warning") {
                GlassSurface(accentTint = palette.signalMedium, elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Location permission needed for SSID & channel scan",
                            style = MaterialTheme.typography.titleMedium.copy(color = palette.textPrimary)
                        )
                        Text(
                            text = "Android shields Wi-Fi network names and nearby access point lists until Location permission is granted.",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                        PremiumButton(
                            text = "Grant Location Access",
                            onClick = onRequestPermissions,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item(key = "wifi_hero") {
            GlassSurface(
                accentTint = if (wifi.isConnected) tierColor else palette.textMuted,
                elevated = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        (if (wifi.isConnected) palette.electricCyan else palette.textMuted)
                                            .copy(alpha = 0.14f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (wifi.isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                                    contentDescription = null,
                                    tint = if (wifi.isConnected) palette.electricCyan else palette.textMuted
                                )
                            }
                            Column {
                                Text(
                                    text = wifi.wifiStandard.uppercase(),
                                    style = TikiTextStyles.TechLabel.copy(color = palette.neonBlue)
                                )
                                Text(
                                    text = wifi.ssid ?: if (wifi.isEnabled) "Not Connected" else "Wi-Fi Disabled",
                                    style = MaterialTheme.typography.headlineMedium.copy(color = palette.textPrimary),
                                    maxLines = 1
                                )
                                Text(
                                    text = wifi.bssid ?: "BSSID Unavailable",
                                    color = palette.textMuted,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = wifi.rssiDbm?.let { "$it dBm" } ?: "--",
                                style = TikiTextStyles.MetricLarge.copy(color = tierColor)
                            )
                            Text(
                                text = "${wifi.qualityPercent}% · ${tier.label}",
                                style = TikiTextStyles.TechLabel.copy(color = palette.textSecondary)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        WifiSpecCell("BAND", wifi.bandLabel)
                        WifiSpecCell("CHANNEL", wifi.channel?.let { "Ch $it" } ?: "--")
                        WifiSpecCell("FREQ", wifi.frequencyMhz?.let { "$it MHz" } ?: "--")
                        WifiSpecCell("LINK", wifi.linkSpeedMbps?.let { "$it Mbps" } ?: "--")
                    }
                }
            }
        }

        item(key = "rssi_graph") {
            GlassSurface(elevated = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RSSI VARIATION GRAPH",
                            style = TikiTextStyles.TechLabel.copy(color = palette.textSecondary)
                        )
                        Text(
                            text = "${history.size} SAMPLES",
                            style = TikiTextStyles.TechLabel.copy(color = palette.textMuted)
                        )
                    }

                    if (history.isEmpty()) {
                        Text(
                            text = "Connect to a Wi-Fi network to observe live RSSI stability.",
                            color = palette.textMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    } else {
                        LiveSignalWaveform(
                            samplesDbm = history,
                            accentColor = palette.electricCyan
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            WifiSpecCell("MIN", minRssi?.let { "$it dBm" } ?: "--")
                            WifiSpecCell("AVG", avgRssi?.let { "$it dBm" } ?: "--")
                            WifiSpecCell("PEAK", maxRssi?.let { "$it dBm" } ?: "--")
                        }
                    }
                }
            }
        }

        item(key = "diagnostics") {
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "CONNECTION TELEMETRY",
                        style = TikiTextStyles.TechLabel.copy(color = palette.textMuted)
                    )
                    DiagnosticRow("IPv4 Address", wifi.ipAddress ?: "--")
                    DiagnosticRow("Gateway", wifi.gateway ?: "--")
                    DiagnosticRow("DNS Server", wifi.dnsServer ?: "--")
                    DiagnosticRow(
                        "RX / TX Link",
                        if (wifi.rxLinkSpeedMbps != null || wifi.txLinkSpeedMbps != null) {
                            "${wifi.rxLinkSpeedMbps ?: "--"} / ${wifi.txLinkSpeedMbps ?: "--"} Mbps"
                        } else {
                            wifi.linkSpeedMbps?.let { "$it Mbps" } ?: "--"
                        }
                    )
                }
            }
        }

        item(key = "neighbors_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NEARBY ACCESS POINTS",
                    style = TikiTextStyles.TechLabel.copy(color = palette.textMuted)
                )
                Text(
                    text = "${wifi.neighbors.size} DETECTED",
                    style = TikiTextStyles.TechLabel.copy(color = palette.neonBlue)
                )
            }
        }

        if (wifi.neighbors.isEmpty()) {
            item(key = "neighbors_empty") {
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (wifi.isLocationRequiredForSsid)
                            "Grant Location permission to populate nearby Wi-Fi channels."
                        else
                            "No nearby scan results reported yet by Android WifiManager.",
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(wifi.neighbors, key = { it.bssid + it.frequencyMhz }) { neighbor ->
                NeighborRow(neighbor)
            }
        }
    }
}

@Composable
private fun WifiSpecCell(label: String, value: String) {
    val palette = TikiColors.current
    Column {
        Text(
            text = label,
            style = TikiTextStyles.TechLabel.copy(color = palette.textMuted, fontSize = 9.sp)
        )
        Text(
            text = value,
            color = palette.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    val palette = TikiColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = palette.textSecondary, fontSize = 13.sp)
        Text(text = value, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun NeighborRow(neighbor: WifiNeighbor) {
    val palette = TikiColors.current
    val tierColor = SignalMath.tierForDbm(neighbor.rssiDbm, isCellular = false).themedColor()
    GlassSurface(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Router,
                    contentDescription = null,
                    tint = tierColor,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = neighbor.ssid,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1
                    )
                    Text(
                        text = "${neighbor.bandLabel} · Ch ${neighbor.channel} · ${neighbor.security}",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            Text(
                text = "${neighbor.rssiDbm} dBm",
                style = TikiTextStyles.MetricMedium.copy(color = tierColor, fontSize = 14.sp)
            )
        }
    }
}
