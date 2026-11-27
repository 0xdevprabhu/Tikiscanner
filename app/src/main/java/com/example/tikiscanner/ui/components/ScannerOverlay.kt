package com.example.tikiscanner.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.tikiscanner.data.model.SignalQualityTier
import com.example.tikiscanner.ui.theme.LocalReducedMotion
import com.example.tikiscanner.ui.theme.TikiColors

@Composable
fun ScannerOverlay(
    isScanning: Boolean,
    tier: SignalQualityTier,
    showGrid: Boolean,
    rollDeg: Float,
    pitchDeg: Float,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val palette = TikiColors.current
    val accentColor by animateColorAsState(
        targetValue = if (tier == SignalQualityTier.OFFLINE) palette.electricCyan else tier.themedColor(),
        animationSpec = tween(350),
        label = "scanner_accent"
    )

    val sweepAngle: Float
    val pulseRadiusFactor: Float
    if (!reducedMotion && isScanning) {
        val infinite = rememberInfiniteTransition(label = "scanner_radar")
        val rot by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "radar_sweep"
        )
        val pulse by infinite.animateFloat(
            initialValue = 0.72f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "radar_pulse"
        )
        sweepAngle = rot
        pulseRadiusFactor = pulse
    } else {
        sweepAngle = 0f
        pulseRadiusFactor = 0.85f
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Rotating sweep on GPU layer for 60/120 FPS performance
        if (isScanning && !reducedMotion) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = sweepAngle }
            ) {
                val w = size.width
                val h = size.height
                val center = Offset(w / 2f, h * 0.45f)
                val reticleRadius = size.minDimension * 0.27f
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.72f to Color.Transparent,
                        0.96f to accentColor.copy(alpha = 0.28f),
                        1.0f to accentColor.copy(alpha = 0.55f),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = true,
                    topLeft = Offset(center.x - reticleRadius, center.y - reticleRadius),
                    size = Size(reticleRadius * 2f, reticleRadius * 2f)
                )
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h * 0.45f)
            val reticleRadius = size.minDimension * 0.27f

            if (showGrid) {
                val step = size.minDimension / 6f
                var x = step
                while (x < w) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.06f),
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 0.7.dp.toPx()
                    )
                    x += step
                }
                var y = step
                while (y < h) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.06f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 0.7.dp.toPx()
                    )
                    y += step
                }
            }

            if (isScanning) {
                val waveR = reticleRadius * pulseRadiusFactor
                val waveAlpha = (1.12f - pulseRadiusFactor).coerceIn(0f, 0.48f)
                drawCircle(
                    color = accentColor.copy(alpha = waveAlpha),
                    radius = waveR,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            drawCircle(
                color = accentColor.copy(alpha = if (isScanning) 0.78f else 0.42f),
                radius = reticleRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.20f),
                radius = reticleRadius * 0.55f,
                center = center,
                style = Stroke(width = 0.8.dp.toPx())
            )

            val bSize = reticleRadius * 1.18f
            val arm = 18.dp.toPx()
            val strokeW = 2.2.dp.toPx()
            val corners = listOf(
                Offset(center.x - bSize, center.y - bSize) to Pair(Offset(1f, 0f), Offset(0f, 1f)),
                Offset(center.x + bSize, center.y - bSize) to Pair(Offset(-1f, 0f), Offset(0f, 1f)),
                Offset(center.x - bSize, center.y + bSize) to Pair(Offset(1f, 0f), Offset(0f, -1f)),
                Offset(center.x + bSize, center.y + bSize) to Pair(Offset(-1f, 0f), Offset(0f, -1f))
            )
            corners.forEach { (pt, dirs) ->
                drawLine(
                    color = accentColor,
                    start = pt,
                    end = Offset(pt.x + dirs.first.x * arm, pt.y + dirs.first.y * arm),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accentColor,
                    start = pt,
                    end = Offset(pt.x + dirs.second.x * arm, pt.y + dirs.second.y * arm),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }

            val pitchOffset = (pitchDeg.coerceIn(-45f, 45f) / 45f) * 24.dp.toPx()
            rotate(degrees = -rollDeg.coerceIn(-45f, 45f), pivot = center) {
                val lineHalf = 22.dp.toPx()
                drawLine(
                    color = palette.electricCyan.copy(alpha = 0.75f),
                    start = Offset(center.x - lineHalf, center.y + pitchOffset),
                    end = Offset(center.x - 6.dp.toPx(), center.y + pitchOffset),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = palette.electricCyan.copy(alpha = 0.75f),
                    start = Offset(center.x + 6.dp.toPx(), center.y + pitchOffset),
                    end = Offset(center.x + lineHalf, center.y + pitchOffset),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            drawCircle(
                color = accentColor,
                radius = 3.dp.toPx(),
                center = center
            )
        }
    }
}
