package com.example.tikiscanner.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tikiscanner.BuildConfig
import com.example.tikiscanner.data.model.PermissionSummary
import com.example.tikiscanner.data.preferences.UserPreferences
import com.example.tikiscanner.ui.components.GlassSurface
import com.example.tikiscanner.ui.components.PremiumButton
import com.example.tikiscanner.ui.components.PremiumButtonStyle
import com.example.tikiscanner.ui.components.TikiBrandMark
import com.example.tikiscanner.ui.theme.ThemeMode
import com.example.tikiscanner.ui.theme.TikiColors
import com.example.tikiscanner.ui.theme.TikiTextStyles

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    permissions: PermissionSummary,
    onBack: () -> Unit,
    onSetOperatorAlias: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetScanIntervalMs: (Long) -> Unit,
    onSetReducedMotion: (Boolean) -> Unit,
    onSetCameraReticleGrid: (Boolean) -> Unit,
    onSetPreferBackCamera: (Boolean) -> Unit,
    onSetAutoTriggerWifiScan: (Boolean) -> Unit,
    onSetDefaultFloorLayout: (String) -> Unit,
    onRequestPermissions: () -> Unit,
    onClearAllRecords: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = TikiColors.current
    var showAliasDialog by remember { mutableStateOf(false) }
    var aliasDraft by remember(preferences.operatorAlias) { mutableStateOf(preferences.operatorAlias) }
    var showClearConfirm by remember { mutableStateOf(false) }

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
                        text = "SYSTEM CONFIGURATION",
                        style = TikiTextStyles.TechLabel.copy(color = palette.neonBlue)
                    )
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineLarge.copy(color = palette.textPrimary)
                    )
                }
            }
        }

        // Theme & Appearance
        item(key = "appearance") {
            SettingsSection(title = "THEME & APPEARANCE", icon = Icons.Outlined.Palette) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Appearance Mode",
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            OptionChip(
                                label = mode.label,
                                selected = preferences.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                SettingsActionRow(
                    title = "Operator Greeting Name",
                    subtitle = preferences.operatorAlias,
                    actionLabel = "EDIT",
                    onClick = { showAliasDialog = true }
                )
                SettingsToggleRow(
                    title = "Reduced Motion",
                    subtitle = "Minimize pulsing rings and continuous sweeps",
                    checked = preferences.reducedMotion,
                    onCheckedChange = onSetReducedMotion
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Default Floor Plan Template",
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Studio Loft", "Office Suite", "Multi-Room").forEach { layout ->
                            OptionChip(
                                label = layout,
                                selected = preferences.defaultFloorLayout == layout,
                                onClick = { onSetDefaultFloorLayout(layout) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item(key = "scan_prefs") {
            SettingsSection(title = "SCAN TELEMETRY", icon = Icons.Outlined.Tune) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Sampling Interval",
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(500L to "0.5s Fast", 1000L to "1.0s Balanced", 2000L to "2.0s Eco")
                            .forEach { (ms, label) ->
                                OptionChip(
                                    label = label,
                                    selected = preferences.scanIntervalMs == ms,
                                    onClick = { onSetScanIntervalMs(ms) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                    }
                }
                SettingsToggleRow(
                    title = "Active Wi-Fi Spectrum Refresh",
                    subtitle = "Periodically request nearby AP channel scans",
                    checked = preferences.autoTriggerWifiScan,
                    onCheckedChange = onSetAutoTriggerWifiScan
                )
            }
        }

        item(key = "camera_prefs") {
            SettingsSection(title = "CAMERA & AR HUD", icon = Icons.Outlined.CameraAlt) {
                SettingsToggleRow(
                    title = "Optical Alignment Grid",
                    subtitle = "Show precision coordinate lines in Scanner HUD",
                    checked = preferences.cameraReticleGrid,
                    onCheckedChange = onSetCameraReticleGrid
                )
                SettingsToggleRow(
                    title = "Prefer Rear Camera",
                    subtitle = "Use primary wide lens for spatial scanning",
                    checked = preferences.preferBackCamera,
                    onCheckedChange = onSetPreferBackCamera
                )
            }
        }

        item(key = "permissions") {
            SettingsSection(title = "PERMISSION STATUS", icon = Icons.Outlined.Security) {
                PermissionRow("Camera (Optical HUD)", permissions.cameraGranted)
                PermissionRow("Location (SSID & CellInfo)", permissions.locationGranted)
                PermissionRow("Nearby Wi-Fi Devices", permissions.nearbyWifiGranted)
                PermissionRow("Phone State (SIM / 5G)", permissions.phoneStateGranted)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PremiumButton(
                        text = "Request Missing",
                        style = PremiumButtonStyle.PRIMARY,
                        onClick = onRequestPermissions,
                        modifier = Modifier.weight(1f)
                    )
                    PremiumButton(
                        text = "App Settings",
                        style = PremiumButtonStyle.SECONDARY,
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item(key = "data_mgmt") {
            SettingsSection(title = "DATA MANAGEMENT", icon = Icons.Outlined.DeleteSweep) {
                Text(
                    text = "Measurements, heatmap surveys, and speed benchmarks are stored locally on-device using Room.",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
                PremiumButton(
                    text = "Clear All Saved Telemetry",
                    style = PremiumButtonStyle.DANGER,
                    onClick = { showClearConfirm = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item(key = "about") {
            SettingsSection(title = "ABOUT TIKISCANNER", icon = Icons.Outlined.Info) {
                TikiBrandMark(showTagline = true)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("App Version", color = palette.textSecondary, fontSize = 13.sp)
                    Text(
                        "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        color = palette.neonBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Telemetry Engine", color = palette.textSecondary, fontSize = 13.sp)
                    Text(
                        "Real-Time Android RF & CameraX",
                        color = palette.textPrimary,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }

    if (showAliasDialog) {
        AlertDialog(
            onDismissRequest = { showAliasDialog = false },
            containerColor = palette.secondaryBackground,
            title = { Text("Operator Greeting Name", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = aliasDraft,
                    onValueChange = { aliasDraft = it },
                    label = { Text("Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.neonBlue,
                        unfocusedBorderColor = palette.glassBorder,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSetOperatorAlias(aliasDraft)
                        showAliasDialog = false
                    }
                ) {
                    Text("SAVE", color = palette.neonBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAliasDialog = false }) {
                    Text("CANCEL", color = palette.textSecondary)
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = palette.secondaryBackground,
            title = { Text("Erase Local Telemetry?", color = palette.textPrimary) },
            text = {
                Text(
                    "This permanently deletes all saved scan sessions, heatmap points, and speed test records.",
                    color = palette.textSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllRecords()
                        showClearConfirm = false
                    }
                ) {
                    Text("ERASE ALL", color = palette.signalWeak, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("CANCEL", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    val palette = TikiColors.current
    GlassSurface(elevated = true, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.neonBlue,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = TikiTextStyles.TechLabel.copy(color = palette.neonBlue)
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = TikiColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(text = subtitle, color = palette.textSecondary, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.neonBlue,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.elevatedSurface
            )
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    val palette = TikiColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(text = subtitle, color = palette.textSecondary, fontSize = 12.sp)
        }
        Text(
            text = actionLabel,
            style = TikiTextStyles.TechLabel.copy(color = palette.neonBlue)
        )
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean) {
    val palette = TikiColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = palette.textPrimary, fontSize = 13.sp)
        Text(
            text = if (granted) "GRANTED" else "MISSING",
            style = TikiTextStyles.TechLabel.copy(
                color = if (granted) palette.signalStrong else palette.signalMedium,
                fontSize = 10.sp
            )
        )
    }
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TikiColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) palette.neonBlue.copy(alpha = 0.14f)
                else palette.elevatedSurface
            )
            .border(
                0.85.dp,
                if (selected) palette.neonBlue else Color.Transparent,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) palette.neonBlue else palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
