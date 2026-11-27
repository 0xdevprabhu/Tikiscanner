package com.example.tikiscanner.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tikiscanner.data.local.SignalMeasurementEntity
import com.example.tikiscanner.data.model.LiveTelemetryState
import com.example.tikiscanner.data.model.NetworkTransport
import com.example.tikiscanner.data.model.PermissionSummary
import com.example.tikiscanner.data.model.SignalMath
import com.example.tikiscanner.data.preferences.UserPreferences
import com.example.tikiscanner.ui.components.GlassSurface
import com.example.tikiscanner.ui.components.LiveSignalWaveform
import com.example.tikiscanner.ui.components.NetworkStatusIndicator
import com.example.tikiscanner.ui.components.SignalHistoryItem
import com.example.tikiscanner.ui.components.SignalRing
import com.example.tikiscanner.ui.components.TikiBrandMark
import com.example.tikiscanner.ui.navigation.TikiRoute
import com.example.tikiscanner.ui.theme.LocalReducedMotion
import com.example.tikiscanner.ui.theme.TikiColors
import com.example.tikiscanner.ui.theme.TikiTextStyles
import java.util.Calendar

@Composable
fun HomeScreen(
    telemetry: LiveTelemetryState,
    permissions: PermissionSummary,
    preferences: UserPreferences,
    recentMeasurements: List<SignalMeasurementEntity>,
    onNavigate: (TikiRoute) -> Unit,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TikiColors.current
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Night watch"
        }
    }

    val topGlow = if (palette.isLight) {
        listOf(Color(0xFFEEF3FF), palette.deepMidnight, palette.deepMidnight)
    } else {
        listOf(Color(0xFF0B111E), palette.deepMidnight, palette.deepMidnight)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(topGlow))
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TikiBrandMark(showTagline = true)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NetworkStatusIndicator(
                            transport = telemetry.activeTransport,
                            tier = telemetry.primaryTier,
                            compact = true
                        )
                        IconButton(
                            onClick = { onNavigate(TikiRoute.SETTINGS) },
                            modifier = Modifier
                                .size(38.dp)
                                .then(
                                    if (palette.isLight) {
                                        Modifier.shadow(6.dp, CircleShape, ambientColor = palette.cardShadow)
                                    } else Modifier
                                )
                                .clip(CircleShape)
                                .background(palette.secondaryBackground)
                                .border(0.85.dp, palette.glassBorder, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = "$greeting, ${preferences.operatorAlias}",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            color = palette.textPrimary
                        )
                    )
                    Text(
                        text = "Real-time Wi-Fi & cellular signal intelligence",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = palette.textSecondary
                        )
                    )
                }
            }
        }

        // Permission banner
        item(key = "permission_banner") {
            AnimatedVisibility(
                visible = !permissions.canReadWifiSsid || !permissions.phoneStateGranted,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                GlassSurface(
                    accentTint = palette.signalMedium,
                    elevated = true,
                    onClick = onRequestPermissions,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "UNLOCK FULL RF TELEMETRY",
                                style = TikiTextStyles.TechLabel.copy(color = palette.signalMedium)
                            )
                            Text(
                                text = "Grant Location & Phone permissions to read SSID, nearby channels, and 4G/5G metrics.",
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "GRANT",
                            style = TikiTextStyles.TechLabel.copy(
                                color = if (palette.isLight) Color.White else palette.deepMidnight
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.signalMedium)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Signature Signal Visualization
        item(key = "signal_ring") {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                SignalRing(
                    dbm = telemetry.primaryDbm,
                    qualityPercent = telemetry.primaryQualityPercent,
                    tier = telemetry.primaryTier,
                    sourceLabel = telemetry.primarySourceLabel,
                    isLive = telemetry.activeTransport != NetworkTransport.NONE
                )
            }
        }

        // Quick Actions
        item(key = "quick_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "QUICK ACTIONS",
                    style = TikiTextStyles.TechLabel.copy(color = palette.textMuted)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = "Scanner",
                        subtitle = "Live AR",
                        icon = Icons.Rounded.CenterFocusStrong,
                        accent = palette.electricCyan,
                        onClick = { onNavigate(TikiRoute.SCANNER) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Heatmap",
                        subtitle = "Floor Plan",
                        icon = Icons.Rounded.Grain,
                        accent = palette.softPurple,
                        onClick = { onNavigate(TikiRoute.HEATMAP) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Speed",
                        subtitle = "Mbps",
                        icon = Icons.Rounded.Speed,
                        accent = palette.signalStrong,
                        onClick = { onNavigate(TikiRoute.SPEED_TEST) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "History",
                        subtitle = "Timeline",
                        icon = Icons.Rounded.Timeline,
                        accent = palette.neonBlue,
                        onClick = { onNavigate(TikiRoute.HISTORY) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Network Overview
        item(key = "network_overview") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "ACTIVE INTERFACES",
                    style = TikiTextStyles.TechLabel.copy(color = palette.textMuted)
                )

                val wifi = telemetry.wifi
                val wifiTierColor = SignalMath.tierForDbm(wifi.rssiDbm, isCellular = false).themedColor()
                GlassSurface(
                    accentTint = if (wifi.isConnected) palette.electricCyan else null,
                    elevated = true,
                    onClick = { onNavigate(TikiRoute.WIFI_ANALYSIS) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.electricCyan.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Wifi,
                                        contentDescription = null,
                                        tint = if (wifi.isConnected) palette.electricCyan else palette.textMuted
                                    )
                                }
                                Column {
                                    Text(
                                        text = "WI-FI SPECTRUM",
                                        style = TikiTextStyles.TechLabel.copy(color = palette.neonBlue)
                                    )
                                    Text(
                                        text = wifi.ssid ?: if (wifi.isEnabled) "Disconnected" else "Wi-Fi Disabled",
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = wifi.rssiDbm?.let { "$it dBm" } ?: "-- dBm",
                                    style = TikiTextStyles.MetricLarge.copy(
                                        color = wifiTierColor,
                                        fontSize = 21.sp
                                    )
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ArrowOutward,
                                    contentDescription = "Inspect Wi-Fi",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (telemetry.rssiHistory.size >= 2) {
                            LiveSignalWaveform(
                                samplesDbm = telemetry.rssiHistory,
                                accentColor = palette.electricCyan,
                                modifier = Modifier.height(54.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MiniSpec(label = "BAND", value = wifi.bandLabel)
                            MiniSpec(
                                label = "FREQ",
                                value = wifi.frequencyMhz?.let { "$it MHz" } ?: "--"
                            )
                            MiniSpec(
                                label = "LINK",
                                value = wifi.linkSpeedMbps?.let { "$it Mbps" } ?: "--"
                            )
                            MiniSpec(
                                label = "STATUS",
                                value = if (wifi.isConnected) "ONLINE" else "IDLE"
                            )
                        }
                    }
                }

                val cell = telemetry.cellular
                val cellTierColor = SignalMath.tierForDbm(cell.dbm, isCellular = true).themedColor()
                GlassSurface(
                    accentTint = if (cell.isAvailable) palette.softPurple else null,
                    elevated = true,
                    onClick = { onNavigate(TikiRoute.MOBILE_NETWORK) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "CELLULAR",
                                        style = TikiTextStyles.TechLabel.copy(color = palette.softPurple)
                                    )
                                    Text(
                                        text = cell.networkType,
                                        style = TikiTextStyles.TechLabel.copy(
                                            color = palette.textPrimary,
                                            fontSize = 9.sp
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(palette.elevatedSurface)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = cell.operatorName ?: cell.simOperatorName ?: "No Carrier",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                                Text(
                                    text = if (cell.isActiveData) "Active Data · SIM ${cell.simStateLabel}"
                                    else "Standby · SIM ${cell.simStateLabel}",
                                    color = palette.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = cell.dbm?.let { "$it dBm" } ?: "-- dBm",
                                style = TikiTextStyles.MetricMedium.copy(color = cellTierColor)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            CellularMiniBars(bars = cell.signalBars, activeColor = cellTierColor)
                        }
                    }
                }
            }
        }

        // Recent Activity
        item(key = "recent_activity") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RECENT MEASUREMENTS",
                        style = TikiTextStyles.TechLabel.copy(color = palette.textMuted)
                    )
                    if (recentMeasurements.isNotEmpty()) {
                        Text(
                            text = "VIEW ALL",
                            style = TikiTextStyles.TechLabel.copy(color = palette.neonBlue),
                            modifier = Modifier.clickable { onNavigate(TikiRoute.HISTORY) }
                        )
                    }
                }

                if (recentMeasurements.isEmpty()) {
                    GlassSurface(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No measurements recorded yet",
                                style = MaterialTheme.typography.titleMedium.copy(color = palette.textPrimary)
                            )
                            Text(
                                text = "Launch the AR Scanner or tap the Floor Plan Heatmap to capture your first real RF reading.",
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                } else {
                    Column {
                        recentMeasurements.forEachIndexed { index, item ->
                            SignalHistoryItem(
                                measurement = item,
                                isLast = index == recentMeasurements.lastIndex,
                                onClick = { onNavigate(TikiRoute.HISTORY) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val palette = TikiColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.94f else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "quick_action_scale"
    )
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (palette.isLight) {
                    Modifier.shadow(8.dp, shape, ambientColor = accent.copy(alpha = 0.16f))
                } else Modifier
            )
            .clip(shape)
            .background(palette.secondaryBackground)
            .border(0.85.dp, palette.glassBorder, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Text(
            text = title,
            color = palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Text(
            text = subtitle,
            color = palette.textMuted,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniSpec(label: String, value: String) {
    val palette = TikiColors.current
    Column {
        Text(
            text = label,
            style = TikiTextStyles.TechLabel.copy(color = palette.textMuted, fontSize = 9.sp)
        )
        Text(
            text = value,
            color = palette.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun CellularMiniBars(bars: Int, activeColor: Color) {
    val palette = TikiColors.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        for (i in 1..4) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((5 + i * 3).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (i <= bars) activeColor else palette.elevatedSurface)
            )
        }
    }
}
