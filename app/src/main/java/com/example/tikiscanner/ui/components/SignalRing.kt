package com.example.tikiscanner.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tikiscanner.data.model.SignalQualityTier
import com.example.tikiscanner.ui.theme.LocalReducedMotion
import com.example.tikiscanner.ui.theme.TikiColors
import com.example.tikiscanner.ui.theme.TikiTextStyles
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SignalRing(
    dbm: Int?,
    qualityPercent: Int,
    tier: SignalQualityTier,
    sourceLabel: String,
    isLive: Boolean,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val palette = TikiColors.current
    val signalColor by animateColorAsState(
        targetValue = tier.themedColor(),
        animationSpec = tween(450),
        label = "ring_color"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = (qualityPercent / 100f).coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) tween(100) else spring(dampingRatio = 0.8f, stiffness = 240f),
        label = "ring_progress"
    )

    val orbitAngle: Float
    val pulseScale: Float
    if (!reducedMotion && isLive && dbm != null) {
        val infinite = rememberInfiniteTransition(label = "signal_ring_infinite")
        val rot by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(14000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit"
        )
        val pulse by infinite.animateFloat(
            initialValue = 0.97f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
        orbitAngle = rot
        pulseScale = pulse
    } else {
        orbitAngle = 0f
        pulseScale = 1f
    }

    Box(
        modifier = modifier.size(258.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft circular elevation plate in Light Mode
        Box(
            modifier = Modifier
                .size(214.dp)
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                }
                .then(
                    if (palette.isLight) {
                        Modifier.shadow(
                            elevation = 20.dp,
                            shape = CircleShape,
                            ambientColor = signalColor.copy(alpha = 0.22f),
                            spotColor = palette.neonBlue.copy(alpha = 0.16f)
                        )
                    } else Modifier
                )
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            palette.secondaryBackground,
                            palette.secondaryBackground.copy(alpha = if (palette.isLight) 0.96f else 0.72f)
                        )
                    )
                )
        )

        // Rotating orbital ring strictly on GPU RenderThread
        Canvas(
            modifier = Modifier
                .size(258.dp)
                .graphicsLayer { rotationZ = orbitAngle }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val orbitalRadius = (size.minDimension / 2f) * 0.79f
            val arcSize = Size(orbitalRadius * 2f, orbitalRadius * 2f)
            val topLeft = Offset(center.x - orbitalRadius, center.y - orbitalRadius)
            for (seg in 0 until 3) {
                drawArc(
                    color = palette.electricCyan.copy(alpha = if (palette.isLight) 0.34f else 0.24f),
                    startAngle = seg * 120f + 12f,
                    sweepAngle = 76f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Main signal arc & ticks
        Canvas(modifier = Modifier.size(258.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f

            val tickOuter = maxR * 0.94f
            val tickInner = maxR * 0.89f
            for (i in 0 until 60) {
                val deg = i * 6f - 90f
                val rad = Math.toRadians(deg.toDouble())
                val isMajor = i % 5 == 0
                val rIn = if (isMajor) maxR * 0.865f else tickInner
                val start = Offset(
                    center.x + (rIn * cos(rad)).toFloat(),
                    center.y + (rIn * sin(rad)).toFloat()
                )
                val end = Offset(
                    center.x + (tickOuter * cos(rad)).toFloat(),
                    center.y + (tickOuter * sin(rad)).toFloat()
                )
                val filled = (i / 60f) <= animatedProgress
                drawLine(
                    color = if (filled) signalColor.copy(alpha = if (isMajor) 0.85f else 0.48f)
                    else palette.textMuted.copy(alpha = if (palette.isLight) 0.25f else 0.22f),
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val mainR = maxR * 0.70f
            val mainTopLeft = Offset(center.x - mainR, center.y - mainR)
            val mainSize = Size(mainR * 2f, mainR * 2f)
            drawArc(
                color = palette.elevatedSurface,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = mainTopLeft,
                size = mainSize,
                style = Stroke(width = 10.dp.toPx())
            )

            if (animatedProgress > 0.01f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to signalColor.copy(alpha = 0.65f),
                        0.5f to signalColor,
                        1.0f to palette.electricCyan,
                        center = center
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = mainTopLeft,
                    size = mainSize,
                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            drawCircle(
                color = palette.hairlineDivider,
                radius = maxR * 0.56f,
                center = center,
                style = Stroke(width = 0.8.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                text = tier.label,
                style = TikiTextStyles.TechLabel.copy(
                    color = signalColor,
                    letterSpacing = 2.sp
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = dbm?.toString() ?: "--",
                    style = TikiTextStyles.MetricHero.copy(
                        color = palette.textPrimary
                    )
                )
                Text(
                    text = " dBm",
                    style = TikiTextStyles.TechLabel.copy(
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        letterSpacing = 0.5.sp
                    ),
                    modifier = Modifier.padding(bottom = 9.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$qualityPercent% QUALITY",
                style = TikiTextStyles.TechLabel.copy(
                    color = palette.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = sourceLabel,
                color = palette.textMuted,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}
