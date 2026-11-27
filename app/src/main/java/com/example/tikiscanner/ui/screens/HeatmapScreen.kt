package com.example.tikiscanner.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tikiscanner.data.local.ScanSessionEntity
import com.example.tikiscanner.data.local.SignalMeasurementEntity
import com.example.tikiscanner.data.model.LiveTelemetryState
import com.example.tikiscanner.data.model.SignalMath
import com.example.tikiscanner.ui.components.GlassSurface
import com.example.tikiscanner.ui.components.HeatmapCanvas
import com.example.tikiscanner.ui.components.PremiumButton
import com.example.tikiscanner.ui.components.PremiumButtonStyle
import com.example.tikiscanner.ui.theme.TikiColors
import com.example.tikiscanner.ui.theme.TikiTextStyles

@Composable
fun HeatmapScreen(
    telemetry: LiveTelemetryState,
    sessions: List<ScanSessionEntity>,
    selectedSessionId: Long?,
    allMeasurements: List<SignalMeasurementEntity>,
    defaultFloorLayout: String,
    onSelectSession: (Long?) -> Unit,
    onCreateSession: (name: String, env: String) -> Unit,
    onPlaceManualPoint: (locationLabel: String, mapX: Float, mapY: Float) -> Unit,
    onAssignMeasurementCoordinates: (measurementId: Long, mapX: Float, mapY: Float) -> Unit,
    onDeleteMeasurement: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TikiColors.current
    var floorLayout by remember(defaultFloorLayout) { mutableStateOf(defaultFloorLayout) }
    var isPlaceMode by remember { mutableStateOf(false) }
    var pendingUnmappedId by remember { mutableStateOf<Long?>(null) }
    var selectedPoint by remember { mutableStateOf<SignalMeasurementEntity?>(null) }
    var pendingPlacement by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var pendingLabel by remember { mutableStateOf("") }
    var showNewSessionDialog by remember { mutableStateOf(false) }
    var newSessionName by remember { mutableStateOf("") }
    var newSessionEnv by remember { mutableStateOf("Studio Loft") }

    val sessionScoped = remember(allMeasurements, selectedSessionId) {
        if (selectedSessionId == null) allMeasurements
        else allMeasurements.filter { it.sessionId == selectedSessionId }
    }
    val filteredPoints = remember(sessionScoped) {
        sessionScoped.filter { it.mapX != null && it.mapY != null }
    }
    val unmappedMeasured = remember(sessionScoped) {
        sessionScoped.filter { it.mapX == null || it.mapY == null }
    }
    val bestPoint = remember(filteredPoints) {
        filteredPoints.filter { it.dbm != null }.maxByOrNull { it.dbm ?: Int.MIN_VALUE }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.deepMidnight)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SPATIAL HEATMAP",
                        style = TikiTextStyles.TechLabel.copy(color = palette.neonBlue)
                    )
                    Text(
                        text = "Signal Floor Plan",
                        style = MaterialTheme.typography.headlineLarge.copy(color = palette.textPrimary)
                    )
                }

                PremiumButton(
                    text = if (isPlaceMode) "Done" else "Drop Pin",
                    icon = if (isPlaceMode) Icons.Rounded.Check else Icons.Rounded.AddLocationAlt,
                    style = if (isPlaceMode) PremiumButtonStyle.PRIMARY else PremiumButtonStyle.SECONDARY,
                    onClick = { isPlaceMode = !isPlaceMode }
                )
            }
        }

        item(key = "session_filter") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SessionFilterPill(
                    label = "All Sessions",
                    selected = selectedSessionId == null,
                    onClick = { onSelectSession(null) }
                )
                sessions.forEach { session ->
                    SessionFilterPill(
                        label = session.name,
                        selected = selectedSessionId == session.id,
                        onClick = { onSelectSession(session.id) }
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.neonBlue.copy(alpha = 0.12f))
                        .border(0.8.dp, palette.neonBlue.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .clickable { showNewSessionDialog = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = palette.neonBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "New Survey",
                            color = palette.neonBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item(key = "layout_selector") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Studio Loft", "Office Suite", "Multi-Room").forEach { layout ->
                    val active = floorLayout == layout
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) palette.secondaryBackground else palette.elevatedSurface.copy(alpha = 0.6f))
                            .border(
                                0.85.dp,
                                if (active) palette.neonBlue else palette.hairlineDivider,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { floorLayout = layout }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = layout,
                            color = if (active) palette.neonBlue else palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        item(key = "mode_banner") {
            AnimatedVisibility(visible = isPlaceMode || pendingUnmappedId != null) {
                GlassSurface(
                    accentTint = if (pendingUnmappedId != null) palette.signalStrong else palette.electricCyan,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (pendingUnmappedId != null) {
                            "Tap the floor plan to place your selected scanner capture as a measured node."
                        } else {
                            "Tap any room or zone on the floor plan to assign a manual signal coordinate (${telemetry.primaryDbm?.let { "$it dBm" } ?: "Offline"})."
                        },
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        if (unmappedMeasured.isNotEmpty()) {
            item(key = "unmapped_scans") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "UNMAPPED SCANNER READINGS (TAP TO PLOT)",
                        style = TikiTextStyles.TechLabel.copy(color = palette.textMuted)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        unmappedMeasured.take(8).forEach { scan ->
                            val active = pendingUnmappedId == scan.id
                            SessionFilterPill(
                                label = "${scan.locationLabel} (${scan.dbm?.let { "$it dBm" } ?: "--"})",
                                selected = active,
                                onClick = {
                                    pendingUnmappedId = if (active) null else scan.id
                                    if (!active) isPlaceMode = false
                                }
                            )
                        }
                    }
                }
            }
        }

        item(key = "heatmap_canvas") {
            HeatmapCanvas(
                points = filteredPoints,
                selectedPointId = selectedPoint?.id,
                bestPointId = bestPoint?.id,
                floorLayout = floorLayout,
                isPlaceMode = isPlaceMode || pendingUnmappedId != null,
                onSelectPoint = { pt -> selectedPoint = pt },
                onPlacePoint = { nx, ny ->
                    val unmappedId = pendingUnmappedId
                    if (unmappedId != null) {
                        onAssignMeasurementCoordinates(unmappedId, nx, ny)
                        pendingUnmappedId = null
                    } else {
                        pendingPlacement = nx to ny
                        pendingLabel = ""
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
            )
        }

        item(key = "legend") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LegendDot("Strong", palette.signalStrong)
                    LegendDot("Medium", palette.signalMedium)
                    LegendDot("Weak", palette.signalWeak)
                }
                Text(
                    text = "● Measured   ◆ Assigned",
                    color = palette.textMuted,
                    fontSize = 11.sp
                )
            }
        }

        if (bestPoint != null) {
            item(key = "best_point") {
                GlassSurface(
                    accentTint = palette.signalStrong,
                    elevated = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(palette.signalStrong.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = palette.signalStrong,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "OPTIMAL SIGNAL ZONE",
                                    style = TikiTextStyles.TechLabel.copy(color = palette.signalStrong)
                                )
                                Text(
                                    text = "${bestPoint.locationLabel} · ${bestPoint.networkName}",
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                        Text(
                            text = "${bestPoint.dbm} dBm",
                            style = TikiTextStyles.MetricMedium.copy(color = palette.signalStrong)
                        )
                    }
                }
            }
        }

        if (selectedPoint != null) {
            val pt = selectedPoint!!
            item(key = "selected_point") {
                val tierColor = SignalMath.tierForDbm(pt.dbm, isCellular = pt.transportType == "CELLULAR").themedColor()
                GlassSurface(
                    accentTint = tierColor,
                    elevated = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (pt.isManualPlacement) "MANUAL ASSIGNED POINT" else "MEASURED SCAN POINT",
                                style = TikiTextStyles.TechLabel.copy(
                                    color = if (pt.isManualPlacement) palette.softPurple else palette.neonBlue
                                )
                            )
                            Text(
                                text = pt.locationLabel,
                                style = MaterialTheme.typography.headlineMedium.copy(color = palette.textPrimary),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Text(
                                text = "${pt.networkName} (${pt.networkSubtype}) · ${pt.qualityPercent}% quality",
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = pt.dbm?.let { "$it dBm" } ?: "--",
                                style = TikiTextStyles.MetricMedium.copy(color = tierColor)
                            )
                            IconButton(
                                onClick = {
                                    onDeleteMeasurement(pt.id)
                                    selectedPoint = null
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete point",
                                    tint = palette.signalWeak
                                )
                            }
                        }
                    }
                }
            }
        } else if (filteredPoints.isEmpty()) {
            item(key = "empty_heatmap") {
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Floor plan has no spatial nodes yet",
                            style = MaterialTheme.typography.titleMedium.copy(color = palette.textPrimary)
                        )
                        Text(
                            text = "Tap \"Drop Pin\" above, then touch anywhere on the floor plan to map your current signal strength.",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }

    if (pendingPlacement != null) {
        val (nx, ny) = pendingPlacement!!
        AlertDialog(
            onDismissRequest = { pendingPlacement = null },
            containerColor = palette.secondaryBackground,
            title = { Text("Assign Floor Plan Point", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Coordinates (${(nx * 100).toInt()}%, ${(ny * 100).toInt()}%) · Reading: ${telemetry.primaryDbm?.let { "$it dBm" } ?: "Offline"}",
                        color = palette.textSecondary,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = pendingLabel,
                        onValueChange = { pendingLabel = it },
                        label = { Text("Zone / Room Name") },
                        placeholder = { Text("e.g. Router Desk") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.neonBlue,
                            unfocusedBorderColor = palette.glassBorder,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onPlaceManualPoint(pendingLabel.ifBlank { "Pinned Zone" }, nx, ny)
                        pendingPlacement = null
                        isPlaceMode = false
                    }
                ) {
                    Text("PLACE PIN", color = palette.neonBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPlacement = null }) {
                    Text("CANCEL", color = palette.textSecondary)
                }
            }
        )
    }

    if (showNewSessionDialog) {
        AlertDialog(
            onDismissRequest = { showNewSessionDialog = false },
            containerColor = palette.secondaryBackground,
            title = { Text("New Survey Session", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newSessionName,
                        onValueChange = { newSessionName = it },
                        label = { Text("Session Name") },
                        placeholder = { Text("e.g. Upstairs 5 GHz Audit") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.neonBlue,
                            unfocusedBorderColor = palette.glassBorder,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newSessionEnv,
                        onValueChange = { newSessionEnv = it },
                        label = { Text("Environment") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.neonBlue,
                            unfocusedBorderColor = palette.glassBorder,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreateSession(
                            newSessionName.ifBlank { "RF Survey" },
                            newSessionEnv.ifBlank { "Studio Loft" }
                        )
                        newSessionName = ""
                        showNewSessionDialog = false
                    }
                ) {
                    Text("CREATE", color = palette.neonBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewSessionDialog = false }) {
                    Text("CANCEL", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun SessionFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = TikiColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) palette.neonBlue.copy(alpha = 0.14f) else palette.secondaryBackground)
            .border(
                0.85.dp,
                if (selected) palette.neonBlue else palette.hairlineDivider,
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (selected) palette.neonBlue else palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val palette = TikiColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(text = label, color = palette.textSecondary, fontSize = 11.sp)
    }
}
