package com.example.tikiscanner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.SimCard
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
import com.example.tikiscanner.ui.components.GlassSurface
import com.example.tikiscanner.ui.components.LiveSignalWaveform
import com.example.tikiscanner.ui.components.PremiumButton
import com.example.tikiscanner.ui.components.SignalGauge
import com.example.tikiscanner.ui.theme.TikiColors
import com.example.tikiscanner.ui.theme.TikiTextStyles

@Composable
fun MobileNetworkScreen(
    telemetry: LiveTelemetryState,
    onBack: () -> Unit,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TikiColors.current
    val cell = telemetry.cellular
    val tier = SignalMath.tierForDbm(cell.dbm, isCellular = true)
    val tierColor = tier.themedColor()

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
                        text = "CELLULAR TELEMETRY",
                        style = TikiTextStyles.TechLabel.copy(color = palette.softPurple)
                    )
                    Text(
                        text = "Mobile Network",
                        style = MaterialTheme.typography.headlineLarge.copy(color = palette.textPrimary)
                    )
                }
            }
        }

        if (cell.isPermissionMissing) {
            item(key = "perm_warning") {
                GlassSurface(accentTint = palette.signalMedium, elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Cellular radio details restricted",
                            style = MaterialTheme.typography.titleMedium.copy(color = palette.textPrimary)
                        )
                        Text(
                            text = "Android requires Location and Phone State permissions to inspect 4G/5G RSRP, PCI, TAC, and SIM carrier status.",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                        PremiumButton(
                            text = "Grant Radio Permissions",
                            onClick = onRequestPermissions,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item(key = "cell_hero") {
            GlassSurface(
                accentTint = tierColor,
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.softPurple.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CellTower,
                                    contentDescription = null,
                                    tint = palette.softPurple
                                )
                            }
                            Column {
                                Text(
                                    text = cell.networkType,
                                    style = TikiTextStyles.TechLabel.copy(color = palette.softPurple)
                                )
                                Text(
                                    text = cell.operatorName ?: cell.simOperatorName ?: "No Carrier Signal",
                                    style = MaterialTheme.typography.headlineMedium.copy(color = palette.textPrimary)
                                )
                            }
                        }

                        Text(
                            text = if (cell.isActiveData) "DATA ACTIVE" else "STANDBY",
                            style = TikiTextStyles.TechLabel.copy(
                                color = if (cell.isActiveData) palette.signalStrong else palette.textMuted
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(palette.elevatedSurface)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SignalGauge(
                            valueText = cell.dbm?.toString() ?: "--",
                            unitText = "dBm",
                            label = "STRENGTH",
                            progress = cell.qualityPercent / 100f,
                            accentColor = tierColor,
                            size = 110.dp
                        )
                        SignalGauge(
                            valueText = "${cell.qualityPercent}",
                            unitText = "%",
                            label = "QUALITY",
                            progress = cell.qualityPercent / 100f,
                            accentColor = palette.softPurple,
                            size = 110.dp
                        )
                        SignalGauge(
                            valueText = "${cell.signalBars}/4",
                            unitText = "BARS",
                            label = tier.label,
                            progress = cell.signalBars / 4f,
                            accentColor = palette.electricCyan,
                            size = 110.dp
                        )
                    }
                }
            }
        }

        item(key = "cell_waveform") {
            GlassSurface(elevated = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "LIVE CELLULAR STABILITY",
                            style = TikiTextStyles.TechLabel.copy(color = palette.textSecondary)
                        )
                        Text(
                            text = "${telemetry.cellularHistory.size} SAMPLES",
                            style = TikiTextStyles.TechLabel.copy(color = palette.textMuted)
                        )
                    }
                    if (telemetry.cellularHistory.isEmpty()) {
                        Text(
                            text = "No cellular RF samples captured on this device.",
                            color = palette.textMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 22.dp)
                        )
                    } else {
                        LiveSignalWaveform(
                            samplesDbm = telemetry.cellularHistory,
                            accentColor = palette.softPurple,
                            minDbm = -135,
                            maxDbm = -55
                        )
                    }
                }
            }
        }

        item(key = "rf_diagnostics") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "RF LAYER DIAGNOSTICS",
                    style = TikiTextStyles.TechLabel.copy(color = palette.textMuted)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RfMetricTile(
                        label = "RSRP",
                        value = cell.rsrpDbm?.let { "$it dBm" } ?: "--",
                        modifier = Modifier.weight(1f)
                    )
                    RfMetricTile(
                        label = "RSRQ",
                        value = cell.rsrqDb?.let { "$it dB" } ?: "--",
                        modifier = Modifier.weight(1f)
                    )
                    RfMetricTile(
                        label = "SNR / ASU",
                        value = cell.rssnrDb?.let { "$it dB" } ?: cell.asuLevel?.let { "$it ASU" } ?: "--",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RfMetricTile(
                        label = "PCI",
                        value = cell.pci?.toString() ?: "--",
                        modifier = Modifier.weight(1f)
                    )
                    RfMetricTile(
                        label = "TAC / LAC",
                        value = cell.tacOrLac?.toString() ?: "--",
                        modifier = Modifier.weight(1f)
                    )
                    RfMetricTile(
                        label = "ROAMING",
                        value = if (cell.isRoaming) "Active" else "Home",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item(key = "sim_card") {
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.elevatedSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SimCard,
                            contentDescription = null,
                            tint = palette.neonBlue
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SIM SUBSCRIPTION",
                            style = TikiTextStyles.TechLabel.copy(color = palette.textMuted)
                        )
                        Text(
                            text = "${cell.simOperatorName ?: "Unknown Carrier"} (${cell.simCountryIso ?: "--"})",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Text(
                            text = "SIM State: ${cell.simStateLabel}",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RfMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = TikiColors.current
    GlassSurface(
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = TikiTextStyles.TechLabel.copy(color = palette.textMuted, fontSize = 9.sp)
            )
            Text(
                text = value,
                style = TikiTextStyles.MetricMedium.copy(
                    color = palette.textPrimary,
                    fontSize = 15.sp
                ),
                maxLines = 1
            )
        }
    }
}
