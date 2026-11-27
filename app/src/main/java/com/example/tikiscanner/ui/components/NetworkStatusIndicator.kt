package com.example.tikiscanner.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tikiscanner.data.model.NetworkTransport
import com.example.tikiscanner.data.model.SignalQualityTier
import com.example.tikiscanner.ui.theme.LocalReducedMotion
import com.example.tikiscanner.ui.theme.TikiColors
import com.example.tikiscanner.ui.theme.TikiTextStyles

@Composable
fun NetworkStatusIndicator(
    transport: NetworkTransport,
    tier: SignalQualityTier,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val reducedMotion = LocalReducedMotion.current
    val palette = TikiColors.current
    val statusColor by animateColorAsState(
        targetValue = tier.themedColor(),
        animationSpec = tween(350),
        label = "status_color"
    )

    val pulseAlpha = if (!reducedMotion && transport != NetworkTransport.NONE) {
        val transition = rememberInfiniteTransition(label = "live_dot")
        val anim by transition.animateFloat(
            initialValue = 0.4f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_alpha"
        )
        anim
    } else {
        0.95f
    }

    val label = when (transport) {
        NetworkTransport.WIFI -> if (compact) "WI-FI" else "WI-FI LIVE"
        NetworkTransport.CELLULAR -> if (compact) "CELL" else "CELLULAR LIVE"
        NetworkTransport.NONE -> "OFFLINE"
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(palette.secondaryBackground.copy(alpha = if (palette.isLight) 0.92f else 0.78f))
            .border(0.85.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(statusColor.copy(alpha = pulseAlpha))
        )
        Text(
            text = label,
            style = TikiTextStyles.TechLabel.copy(
                color = palette.textPrimary,
                letterSpacing = 1.1.sp
            )
        )
    }
}

@Composable
fun TikiBrandMark(
    modifier: Modifier = Modifier,
    showTagline: Boolean = false
) {
    val palette = TikiColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TikiScannerLogo(size = 34.dp)
        Column {
            Text(
                text = "TikiScanner",
                color = palette.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp
            )
            if (showTagline) {
                Text(
                    text = "Scan. Analyze. Optimize.",
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
