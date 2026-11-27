package com.example.tikiscanner.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.tikiscanner.ui.theme.TikiColors

@Composable
fun LiveSignalWaveform(
    samplesDbm: List<Int>,
    accentColor: Color,
    modifier: Modifier = Modifier,
    minDbm: Int = -105,
    maxDbm: Int = -35
) {
    val palette = TikiColors.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(128.dp)
    ) {
        val w = size.width
        val h = size.height
        val gridRows = 4
        for (i in 0..gridRows) {
            val y = h * (i / gridRows.toFloat())
            drawLine(
                color = palette.hairlineDivider,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 0.8.dp.toPx()
            )
        }

        if (samplesDbm.size < 2) {
            if (samplesDbm.size == 1) {
                val norm = ((samplesDbm.first() - minDbm).toFloat() / (maxDbm - minDbm)).coerceIn(0f, 1f)
                val y = h - norm * h
                drawCircle(
                    color = accentColor,
                    radius = 4.dp.toPx(),
                    center = Offset(w * 0.5f, y)
                )
            }
            return@Canvas
        }

        val points = samplesDbm.mapIndexed { idx, value ->
            val x = (idx.toFloat() / (samplesDbm.size - 1).coerceAtLeast(1)) * w
            val norm = ((value - minDbm).toFloat() / (maxDbm - minDbm)).coerceIn(0f, 1f)
            val y = h - (norm * (h - 16.dp.toPx()) + 8.dp.toPx())
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val midX = (prev.x + curr.x) / 2f
                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, h)
            lineTo(points.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(accentColor.copy(alpha = if (palette.isLight) 0.22f else 0.28f), Color.Transparent)
            )
        )

        drawPath(
            path = linePath,
            color = accentColor,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )

        val latest = points.last()
        drawCircle(
            color = accentColor.copy(alpha = 0.26f),
            radius = 8.dp.toPx(),
            center = latest
        )
        drawCircle(
            color = palette.secondaryBackground,
            radius = 3.5.dp.toPx(),
            center = latest
        )
        drawCircle(
            color = accentColor,
            radius = 2.dp.toPx(),
            center = latest
        )
    }
}
