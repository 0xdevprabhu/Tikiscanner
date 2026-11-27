package com.example.tikiscanner.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.tikiscanner.data.local.SignalMeasurementEntity
import com.example.tikiscanner.data.model.SignalMath
import com.example.tikiscanner.ui.theme.TikiColors
import kotlin.math.roundToInt

@Composable
fun HeatmapCanvas(
    points: List<SignalMeasurementEntity>,
    selectedPointId: Long?,
    bestPointId: Long?,
    floorLayout: String,
    isPlaceMode: Boolean,
    onSelectPoint: (SignalMeasurementEntity) -> Unit,
    onPlacePoint: (normX: Float, normY: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TikiColors.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val mappedPoints = remember(points) {
        points.filter { it.mapX != null && it.mapY != null }
    }
    val shape = RoundedCornerShape(24.dp)

    BoxWithConstraints(
        modifier = modifier
            .then(
                if (palette.isLight) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = palette.cardShadow,
                        spotColor = palette.cardShadow
                    )
                } else Modifier
            )
            .clip(shape)
            .background(palette.canvasBackground)
            .border(0.85.dp, palette.glassBorder, shape)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 3.2f)
                    scale = newScale
                    if (newScale > 1.02f) {
                        val maxPanX = size.width * (newScale - 1f) * 0.5f
                        val maxPanY = size.height * (newScale - 1f) * 0.5f
                        offsetX = (offsetX + pan.x).coerceIn(-maxPanX, maxPanX)
                        offsetY = (offsetY + pan.y).coerceIn(-maxPanY, maxPanY)
                    } else {
                        offsetX = 0f
                        offsetY = 0f
                    }
                }
            }
    ) {
        val density = LocalDensity.current
        val boxWidthPx = with(density) { maxWidth.toPx() }
        val boxHeightPx = with(density) { maxHeight.toPx() }
        val halfMarkerPx = with(density) { 17.dp.toPx() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offsetX
                    translationY = offsetY
                }
                .pointerInput(isPlaceMode, boxWidthPx, boxHeightPx) {
                    detectTapGestures { tapOffset ->
                        if (isPlaceMode && boxWidthPx > 0f && boxHeightPx > 0f) {
                            val nx = (tapOffset.x / boxWidthPx).coerceIn(0.06f, 0.94f)
                            val ny = (tapOffset.y / boxHeightPx).coerceIn(0.06f, 0.94f)
                            onPlacePoint(nx, ny)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                val gridColor = if (palette.isLight) {
                    palette.neonBlue.copy(alpha = 0.08f)
                } else {
                    Color.White.copy(alpha = 0.04f)
                }
                val cols = 10
                val rows = 10
                for (c in 1 until cols) {
                    val x = w * (c / cols.toFloat())
                    drawLine(gridColor, Offset(x, 0f), Offset(x, h), 0.75.dp.toPx())
                }
                for (r in 1 until rows) {
                    val y = h * (r / rows.toFloat())
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), 0.75.dp.toPx())
                }

                val wallColor = palette.floorWall
                val wallStroke = Stroke(width = 1.8.dp.toPx())
                val padX = w * 0.07f
                val padY = h * 0.08f
                val planW = w - padX * 2f
                val planH = h - padY * 2f

                drawRect(
                    color = wallColor,
                    topLeft = Offset(padX, padY),
                    size = Size(planW, planH),
                    style = wallStroke
                )

                when (floorLayout) {
                    "Office Suite" -> {
                        drawLine(wallColor, Offset(padX + planW * 0.42f, padY), Offset(padX + planW * 0.42f, padY + planH * 0.55f), 1.8.dp.toPx())
                        drawLine(wallColor, Offset(padX + planW * 0.42f, padY + planH * 0.72f), Offset(padX + planW * 0.42f, padY + planH), 1.8.dp.toPx())
                        drawLine(wallColor, Offset(padX + planW * 0.42f, padY + planH * 0.45f), Offset(padX + planW, padY + planH * 0.45f), 1.8.dp.toPx())
                        drawLine(wallColor, Offset(padX, padY + planH * 0.52f), Offset(padX + planW * 0.28f, padY + planH * 0.52f), 1.8.dp.toPx())
                    }
                    "Multi-Room" -> {
                        drawLine(wallColor, Offset(padX + planW * 0.5f, padY), Offset(padX + planW * 0.5f, padY + planH * 0.38f), 1.8.dp.toPx())
                        drawLine(wallColor, Offset(padX + planW * 0.5f, padY + planH * 0.56f), Offset(padX + planW * 0.5f, padY + planH), 1.8.dp.toPx())
                        drawLine(wallColor, Offset(padX, padY + planH * 0.48f), Offset(padX + planW * 0.36f, padY + planH * 0.48f), 1.8.dp.toPx())
                        drawLine(wallColor, Offset(padX + planW * 0.64f, padY + planH * 0.52f), Offset(padX + planW, padY + planH * 0.52f), 1.8.dp.toPx())
                    }
                    else -> {
                        drawLine(wallColor, Offset(padX + planW * 0.56f, padY), Offset(padX + planW * 0.56f, padY + planH * 0.36f), 1.8.dp.toPx())
                        drawLine(wallColor, Offset(padX + planW * 0.56f, padY + planH * 0.36f), Offset(padX + planW * 0.82f, padY + planH * 0.36f), 1.8.dp.toPx())
                        drawLine(wallColor, Offset(padX, padY + planH * 0.62f), Offset(padX + planW * 0.34f, padY + planH * 0.62f), 1.8.dp.toPx())
                    }
                }

                mappedPoints.forEach { pt ->
                    val cx = (pt.mapX ?: 0.5f) * w
                    val cy = (pt.mapY ?: 0.5f) * h
                    val tier = SignalMath.tierForDbm(pt.dbm, isCellular = pt.transportType == "CELLULAR")
                    val tierColor = when (tier) {
                        com.example.tikiscanner.data.model.SignalQualityTier.EXCELLENT,
                        com.example.tikiscanner.data.model.SignalQualityTier.GOOD -> palette.signalStrong
                        com.example.tikiscanner.data.model.SignalQualityTier.FAIR -> palette.signalMedium
                        com.example.tikiscanner.data.model.SignalQualityTier.WEAK -> palette.signalWeak
                        com.example.tikiscanner.data.model.SignalQualityTier.OFFLINE -> palette.textMuted
                    }
                    val fieldRadius = w * 0.24f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tierColor.copy(alpha = if (palette.isLight) 0.32f else 0.28f),
                                tierColor.copy(alpha = 0.09f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = fieldRadius
                        ),
                        radius = fieldRadius,
                        center = Offset(cx, cy)
                    )
                }
            }

            mappedPoints.forEach { pt ->
                key(pt.id) {
                    val px = ((pt.mapX ?: 0.5f) * boxWidthPx - halfMarkerPx).roundToInt()
                    val py = ((pt.mapY ?: 0.5f) * boxHeightPx - halfMarkerPx).roundToInt()
                    SignalPoint(
                        measurement = pt,
                        isSelected = pt.id == selectedPointId,
                        isBestLocation = pt.id == bestPointId,
                        onClick = { onSelectPoint(pt) },
                        modifier = Modifier.offset { IntOffset(px, py) }
                    )
                }
            }
        }
    }
}
