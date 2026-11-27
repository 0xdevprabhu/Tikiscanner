package com.example.tikiscanner.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tikiscanner.data.model.SpeedTestPhase
import com.example.tikiscanner.ui.theme.LocalReducedMotion
import com.example.tikiscanner.ui.theme.TikiColors
import com.example.tikiscanner.ui.theme.TikiTextStyles
import java.util.Locale
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin

@Composable
fun AnimatedSpeedometer(
    mbps: Float,
    phase: SpeedTestPhase,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val palette = TikiColors.current
    val normalizedTarget = if (mbps <= 0f) 0f else (ln(1f + mbps) / ln(1001f)).coerceIn(0f, 1f)

    val animatedNeedle by animateFloatAsState(
        targetValue = normalizedTarget,
        animationSpec = if (reducedMotion) tween(120) else spring(
            dampingRatio = 0.74f,
            stiffness = 200f
        ),
        label = "speed_needle"
    )

    val phaseColor by animateColorAsState(
        targetValue = when (phase) {
            SpeedTestPhase.PING -> palette.softPurple
            SpeedTestPhase.DOWNLOAD -> palette.electricCyan
            SpeedTestPhase.UPLOAD -> palette.signalStrong
            SpeedTestPhase.COMPLETED -> palette.neonBlue
            SpeedTestPhase.ERROR -> palette.signalWeak
            SpeedTestPhase.IDLE -> palette.textSecondary
        },
        animationSpec = tween(350),
        label = "speed_phase_color"
    )

    val phaseLabel = when (phase) {
        SpeedTestPhase.IDLE -> "READY"
        SpeedTestPhase.PING -> "MEASURING LATENCY"
        SpeedTestPhase.DOWNLOAD -> "DOWNLOAD STREAM"
        SpeedTestPhase.UPLOAD -> "UPLOAD STREAM"
        SpeedTestPhase.COMPLETED -> "TEST COMPLETE"
        SpeedTestPhase.ERROR -> "TEST INTERRUPTED"
    }

    Box(
        modifier = modifier.size(268.dp),
        contentAlignment = Alignment.Center
    ) {
        if (palette.isLight) {
            Box(
                modifier = Modifier
                    .size(230.dp)
                    .shadow(
                        elevation = 18.dp,
                        shape = CircleShape,
                        ambientColor = phaseColor.copy(alpha = 0.22f),
                        spotColor = palette.neonBlue.copy(alpha = 0.14f)
                    )
                    .clip(CircleShape)
                    .background(palette.secondaryBackground)
            )
        }

        Canvas(modifier = Modifier.size(268.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f
            val startDeg = 135f
            val totalSweep = 270f

            val outerR = maxR * 0.92f
            drawArc(
                color = palette.elevatedSurface,
                startAngle = startDeg,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = Offset(center.x - outerR, center.y - outerR),
                size = Size(outerR * 2f, outerR * 2f),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
            )
            if (progress > 0.01f) {
                drawArc(
                    color = phaseColor.copy(alpha = 0.78f),
                    startAngle = startDeg,
                    sweepAngle = totalSweep * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(center.x - outerR, center.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            val mainR = maxR * 0.78f
            val mainTopLeft = Offset(center.x - mainR, center.y - mainR)
            val mainSize = Size(mainR * 2f, mainR * 2f)
            drawArc(
                color = palette.elevatedSurface,
                startAngle = startDeg,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = mainTopLeft,
                size = mainSize,
                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
            )

            if (animatedNeedle > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to palette.neonBlue,
                        0.5f to phaseColor,
                        1.0f to palette.signalStrong,
                        center = center
                    ),
                    startAngle = startDeg,
                    sweepAngle = totalSweep * animatedNeedle,
                    useCenter = false,
                    topLeft = mainTopLeft,
                    size = mainSize,
                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            val tickCount = 36
            for (i in 0..tickCount) {
                val frac = i / tickCount.toFloat()
                val deg = startDeg + frac * totalSweep
                val rad = Math.toRadians(deg.toDouble())
                val isMajor = i % 6 == 0
                val rOut = maxR * 0.65f
                val rIn = if (isMajor) maxR * 0.56f else maxR * 0.60f
                drawLine(
                    color = if (frac <= animatedNeedle) phaseColor.copy(alpha = 0.85f)
                    else palette.textMuted.copy(alpha = 0.32f),
                    start = Offset(
                        center.x + (rIn * cos(rad)).toFloat(),
                        center.y + (rIn * sin(rad)).toFloat()
                    ),
                    end = Offset(
                        center.x + (rOut * cos(rad)).toFloat(),
                        center.y + (rOut * sin(rad)).toFloat()
                    ),
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val needleDeg = startDeg + animatedNeedle * totalSweep
            val needleRad = Math.toRadians(needleDeg.toDouble())
            val needleTip = Offset(
                center.x + (maxR * 0.68f * cos(needleRad)).toFloat(),
                center.y + (maxR * 0.68f * sin(needleRad)).toFloat()
            )
            val needleTail = Offset(
                center.x + (maxR * 0.14f * cos(needleRad)).toFloat(),
                center.y + (maxR * 0.14f * sin(needleRad)).toFloat()
            )
            drawLine(
                color = palette.textPrimary,
                start = needleTail,
                end = needleTip,
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = phaseColor,
                radius = 4.dp.toPx(),
                center = needleTip
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(top = 28.dp)
        ) {
            Text(
                text = String.format(Locale.US, "%.1f", mbps),
                style = TikiTextStyles.MetricHero.copy(
                    color = palette.textPrimary,
                    fontSize = 42.sp
                )
            )
            Text(
                text = "Mbps",
                style = TikiTextStyles.TechLabel.copy(
                    color = phaseColor,
                    fontSize = 12.sp,
                    letterSpacing = 1.6.sp
                )
            )
            Text(
                text = phaseLabel,
                style = TikiTextStyles.TechLabel.copy(
                    color = palette.textSecondary,
                    fontSize = 10.sp
                ),
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
