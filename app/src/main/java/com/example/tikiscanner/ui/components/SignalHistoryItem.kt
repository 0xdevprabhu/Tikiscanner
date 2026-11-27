package com.example.tikiscanner.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tikiscanner.data.local.SignalMeasurementEntity
import com.example.tikiscanner.data.model.SignalMath
import com.example.tikiscanner.ui.theme.TikiColors
import com.example.tikiscanner.ui.theme.TikiTextStyles
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SignalHistoryItem(
    measurement: SignalMeasurementEntity,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null
) {
    val palette = TikiColors.current
    val isCellular = measurement.transportType == "CELLULAR"
    val tier = SignalMath.tierForDbm(measurement.dbm, isCellular = isCellular)
    val tierColor = tier.themedColor()
    val timeText = remember(measurement.timestamp) {
        SimpleDateFormat("MMM d · HH:mm:ss", Locale.getDefault())
            .format(Date(measurement.timestamp))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(24.dp).fillMaxHeight()
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(tierColor)
                    .border(2.dp, palette.deepMidnight, CircleShape)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(1.2.dp)
                        .weight(1f)
                        .background(palette.hairlineDivider)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        GlassSurface(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 10.dp)
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(20.dp),
            accentTint = tierColor.copy(alpha = 0.55f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(tierColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (measurement.transportType) {
                            "WIFI" -> Icons.Rounded.Wifi
                            "CELLULAR" -> Icons.Rounded.CellTower
                            else -> Icons.Rounded.WifiOff
                        },
                        contentDescription = null,
                        tint = tierColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = measurement.locationLabel,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            ),
                            maxLines = 1
                        )
                        if (measurement.isManualPlacement) {
                            Text(
                                text = "PINNED",
                                style = TikiTextStyles.TechLabel.copy(
                                    fontSize = 8.sp,
                                    color = palette.softPurple
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(palette.softPurple.copy(alpha = 0.14f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${measurement.networkName} · ${measurement.networkSubtype}",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                    Text(
                        text = timeText,
                        color = palette.textMuted,
                        fontSize = 11.sp
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = measurement.dbm?.let { "$it dBm" } ?: "-- dBm",
                        style = TikiTextStyles.MetricMedium.copy(
                            color = tierColor,
                            fontSize = 15.sp
                        )
                    )
                    Text(
                        text = "${measurement.qualityPercent}%",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }

                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete measurement",
                            tint = palette.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
