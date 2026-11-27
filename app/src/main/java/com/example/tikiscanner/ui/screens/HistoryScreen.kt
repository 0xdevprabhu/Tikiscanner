package com.example.tikiscanner.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tikiscanner.data.local.ScanSessionEntity
import com.example.tikiscanner.data.local.SignalMeasurementEntity
import com.example.tikiscanner.data.model.SignalMath
import com.example.tikiscanner.data.model.SignalQualityTier
import com.example.tikiscanner.ui.components.GlassSurface
import com.example.tikiscanner.ui.components.PremiumButton
import com.example.tikiscanner.ui.components.PremiumButtonStyle
import com.example.tikiscanner.ui.components.SignalHistoryItem
import com.example.tikiscanner.ui.theme.TikiColors
import com.example.tikiscanner.ui.theme.TikiTextStyles
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HistoryFilter(val label: String) {
    ALL("All"),
    WIFI("Wi-Fi"),
    CELLULAR("Cellular"),
    STRONG("Strong"),
    WEAK("Weak")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    sessions: List<ScanSessionEntity>,
    measurements: List<SignalMeasurementEntity>,
    onDeleteMeasurement: (Long) -> Unit,
    onDeleteSession: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TikiColors.current
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    var selectedSessionId by remember { mutableStateOf<Long?>(null) }
    var detailMeasurement by remember { mutableStateOf<SignalMeasurementEntity?>(null) }

    val filtered = remember(measurements, searchQuery, activeFilter, selectedSessionId) {
        measurements.filter { item ->
            val matchesSession = selectedSessionId == null || item.sessionId == selectedSessionId
            val matchesQuery = searchQuery.isBlank() ||
                item.locationLabel.contains(searchQuery, ignoreCase = true) ||
                item.networkName.contains(searchQuery, ignoreCase = true) ||
                item.notes.contains(searchQuery, ignoreCase = true)
            val tier = SignalMath.tierForDbm(item.dbm, isCellular = item.transportType == "CELLULAR")
            val matchesFilter = when (activeFilter) {
                HistoryFilter.ALL -> true
                HistoryFilter.WIFI -> item.transportType == "WIFI"
                HistoryFilter.CELLULAR -> item.transportType == "CELLULAR"
                HistoryFilter.STRONG -> tier == SignalQualityTier.EXCELLENT || tier == SignalQualityTier.GOOD
                HistoryFilter.WEAK -> tier == SignalQualityTier.WEAK || tier == SignalQualityTier.FAIR
            }
            matchesSession && matchesQuery && matchesFilter
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.deepMidnight)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = "SIGNAL ARCHIVE",
                    style = TikiTextStyles.TechLabel.copy(color = palette.neonBlue)
                )
                Text(
                    text = "Scan History",
                    style = MaterialTheme.typography.headlineLarge.copy(color = palette.textPrimary)
                )
            }
        }

        item(key = "search_bar") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search location, SSID, or notes...", color = palette.textMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = palette.textSecondary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = palette.textSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.secondaryBackground,
                    unfocusedContainerColor = palette.secondaryBackground,
                    focusedBorderColor = palette.neonBlue,
                    unfocusedBorderColor = palette.glassBorder,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "filter_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HistoryFilter.entries.forEach { filter ->
                    val selected = filter == activeFilter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) palette.neonBlue.copy(alpha = 0.14f)
                                else palette.secondaryBackground
                            )
                            .border(
                                0.85.dp,
                                if (selected) palette.neonBlue else palette.hairlineDivider,
                                RoundedCornerShape(50)
                            )
                            .clickable { activeFilter = filter }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = filter.label,
                            color = if (selected) palette.neonBlue else palette.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (sessions.isNotEmpty()) {
            item(key = "sessions_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "SESSIONS (${sessions.size})",
                        style = TikiTextStyles.TechLabel.copy(color = palette.textMuted)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        sessions.forEach { session ->
                            val selected = selectedSessionId == session.id
                            val count = measurements.count { it.sessionId == session.id }
                            GlassSurface(
                                accentTint = if (selected) palette.neonBlue else null,
                                elevated = selected,
                                shape = RoundedCornerShape(16.dp),
                                onClick = {
                                    selectedSessionId = if (selected) null else session.id
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = session.name,
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "${session.environmentType} · $count pts",
                                            color = palette.textSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteSession(session.id) },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete session",
                                            tint = palette.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "timeline_count") {
            Text(
                text = "TIMELINE (${filtered.size})",
                style = TikiTextStyles.TechLabel.copy(color = palette.textMuted)
            )
        }

        if (filtered.isEmpty()) {
            item(key = "empty_history") {
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (measurements.isEmpty()) "No saved measurements" else "No matching records",
                            style = MaterialTheme.typography.titleMedium.copy(color = palette.textPrimary)
                        )
                        Text(
                            text = if (measurements.isEmpty()) {
                                "Capture measurements from the Scanner or Heatmap to build your signal timeline."
                            } else {
                                "Adjust your search query or active filter chips."
                            },
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filtered, key = { _, item -> item.id }) { index, item ->
                SignalHistoryItem(
                    measurement = item,
                    isLast = index == filtered.lastIndex,
                    onClick = { detailMeasurement = item },
                    onDelete = { onDeleteMeasurement(item.id) }
                )
            }
        }
    }

    if (detailMeasurement != null) {
        val m = detailMeasurement!!
        val isCellular = m.transportType == "CELLULAR"
        val tier = SignalMath.tierForDbm(m.dbm, isCellular = isCellular)
        val tierColor = tier.themedColor()
        val formattedTime = remember(m.timestamp) {
            SimpleDateFormat("EEEE, MMM d yyyy · HH:mm:ss", Locale.getDefault())
                .format(Date(m.timestamp))
        }
        val sessionName = sessions.firstOrNull { it.id == m.sessionId }?.name ?: "Default Survey"

        ModalBottomSheet(
            onDismissRequest = { detailMeasurement = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.secondaryBackground,
            contentColor = palette.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (m.isManualPlacement) "MANUAL FLOOR-PLAN NODE" else "SCANNER MEASUREMENT",
                    style = TikiTextStyles.TechLabel.copy(color = tierColor)
                )
                Text(
                    text = m.locationLabel,
                    style = MaterialTheme.typography.headlineLarge.copy(color = palette.textPrimary)
                )
                Text(text = formattedTime, color = palette.textSecondary, fontSize = 12.sp)

                GlassSurface(accentTint = tierColor, elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "SIGNAL STRENGTH",
                                style = TikiTextStyles.TechLabel.copy(color = palette.textMuted)
                            )
                            Text(
                                text = m.dbm?.let { "$it dBm" } ?: "-- dBm",
                                style = TikiTextStyles.MetricLarge.copy(color = tierColor)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = tier.label,
                                style = TikiTextStyles.TechLabel.copy(color = tierColor)
                            )
                            Text(
                                text = "${m.qualityPercent}% Quality",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                DetailLine("Session", sessionName)
                DetailLine("Interface", "${m.transportType} · ${m.networkSubtype}")
                DetailLine("Network", m.networkName)
                m.frequencyMhz?.let { DetailLine("Frequency", "$it MHz (${SignalMath.frequencyToBandLabel(it)})") }
                m.linkSpeedMbps?.let { DetailLine("Link Speed", "$it Mbps") }
                if (m.mapX != null && m.mapY != null) {
                    DetailLine("Floor Coordinates", "X ${(m.mapX * 100).toInt()}%, Y ${(m.mapY * 100).toInt()}%")
                }
                if (m.notes.isNotBlank()) {
                    DetailLine("Notes", m.notes)
                }

                Spacer(modifier = Modifier.height(6.dp))
                PremiumButton(
                    text = "Delete Record",
                    icon = Icons.Outlined.DeleteOutline,
                    style = PremiumButtonStyle.DANGER,
                    onClick = {
                        onDeleteMeasurement(m.id)
                        detailMeasurement = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    val palette = TikiColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = palette.textSecondary, fontSize = 13.sp)
        Text(text = value, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
