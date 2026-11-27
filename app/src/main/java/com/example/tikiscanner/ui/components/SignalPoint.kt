package com.example.tikiscanner.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tikiscanner.data.local.SignalMeasurementEntity
import com.example.tikiscanner.data.model.SignalMath
import com.example.tikiscanner.ui.theme.LocalReducedMotion
import com.example.tikiscanner.ui.theme.TikiColors

@Composable
fun SignalPoint(
    measurement: SignalMeasurementEntity,
    isSelected: Boolean,
    isBestLocation: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val palette = TikiColors.current
    val isCellular = measurement.transportType == "CELLULAR"
    val tier = SignalMath.tierForDbm(measurement.dbm, isCellular = isCellular)
    val pointColor = tier.themedColor()

    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.24f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 360f),
        label = "point_scale"
    )

    val haloAlpha = if (isSelected && !reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "selected_point_halo")
        val anim by infinite.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.72f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "halo_alpha"
        )
        anim
    } else if (isSelected) {
        0.55f
    } else {
        0f
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier.size(34.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(34.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)

                if (isSelected) {
                    drawCircle(
                        color = pointColor.copy(alpha = haloAlpha),
                        radius = 15.dp.toPx(),
                        center = c,
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }

                if (isBestLocation) {
                    drawCircle(
                        color = palette.neonBlue,
                        radius = 12.dp.toPx(),
                        center = c,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }

                if (measurement.isManualPlacement) {
                    val r = 7.5.dp.toPx()
                    val diamond = Path().apply {
                        moveTo(c.x, c.y - r)
                        lineTo(c.x + r, c.y)
                        lineTo(c.x, c.y + r)
                        lineTo(c.x - r, c.y)
                        close()
                    }
                    drawPath(diamond, color = pointColor.copy(alpha = 0.30f))
                    drawPath(
                        diamond,
                        color = pointColor,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(color = palette.secondaryBackground, radius = 2.2.dp.toPx(), center = c)
                } else {
                    drawCircle(
                        color = pointColor.copy(alpha = 0.28f),
                        radius = 10.dp.toPx(),
                        center = c
                    )
                    drawCircle(
                        color = pointColor,
                        radius = 6.2.dp.toPx(),
                        center = c
                    )
                    drawCircle(
                        color = palette.secondaryBackground,
                        radius = 2.2.dp.toPx(),
                        center = c
                    )
                }
            }
        }
        Text(
            text = measurement.dbm?.let { "$it" } ?: "--",
            color = if (isSelected) palette.textPrimary else palette.textSecondary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 1.dp)
        )
    }
}
