package com.example.tikiscanner.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tikiscanner.R
import com.example.tikiscanner.ui.theme.LocalReducedMotion
import com.example.tikiscanner.ui.theme.TikiColors
import com.example.tikiscanner.ui.theme.TikiTextStyles

@Composable
fun TikiScannerLogo(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.ic_tikiscanner_logo),
        contentDescription = "TikiScanner Logo",
        modifier = modifier.size(size)
    )
}

@Composable
fun TikiScannerLoadingAnimation(
    modifier: Modifier = Modifier,
    showBrandingText: Boolean = true,
    statusText: String = "Initializing RF Telemetry"
) {
    val reducedMotion = LocalReducedMotion.current
    var entered by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        entered = true
    }

    val logoScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.72f,
        animationSpec = if (reducedMotion) tween(120) else spring(
            dampingRatio = 0.65f,
            stiffness = 260f
        ),
        label = "logo_scale"
    )
    val textAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 480, delayMillis = 120),
        label = "brand_alpha"
    )

    val infinite = rememberInfiniteTransition(label = "tiki_loader")
    val ringRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (reducedMotion) 8000 else 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "loader_ring_rot"
    )
    val waveProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_progress"
    )
    val dotPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_phase"
    )

    val cyan = TikiColors.ElectricCyan
    val blue = TikiColors.NeonBlue
    val purple = TikiColors.SoftPurple

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(164.dp),
            contentAlignment = Alignment.Center
        ) {
            // Outward animated Wi-Fi waves (GPU draw phase only)
            if (!reducedMotion) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(this.size.width / 2f, this.size.height / 2f)
                    val baseR = this.size.minDimension * 0.34f
                    val maxExpand = this.size.minDimension * 0.14f

                    for (w in 0..1) {
                        val p = (waveProgress + w * 0.5f) % 1f
                        val r = baseR + maxExpand * p
                        val alpha = (1f - p) * 0.36f
                        drawCircle(
                            color = if (w == 0) cyan.copy(alpha = alpha) else purple.copy(alpha = alpha),
                            radius = r,
                            center = center,
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }
                }
            }

            // Smooth GPU-rotated circular signal ring
            Canvas(
                modifier = Modifier
                    .size(134.dp)
                    .graphicsLayer { rotationZ = if (reducedMotion) 0f else ringRotation }
            ) {
                val inset = 3.dp.toPx()
                val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to cyan.copy(alpha = 0.05f),
                        0.45f to cyan,
                        0.75f to blue,
                        1.0f to purple
                    ),
                    startAngle = 0f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Soft backdrop glow + TikiScanner Vector Logo
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .graphicsLayer {
                        scaleX = logoScale
                        scaleY = logoScale
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                cyan.copy(alpha = 0.14f),
                                blue.copy(alpha = 0.06f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                TikiScannerLogo(size = 84.dp)
            }
        }

        if (showBrandingText) {
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer { alpha = textAlpha }
            ) {
                Text(
                    text = "TikiScanner",
                    style = MaterialTheme.typography.displayMedium.copy(
                        color = TikiColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Scan. Analyze. Optimize.",
                    style = TikiTextStyles.TechLabel.copy(
                        color = TikiColors.NeonBlue,
                        fontSize = 11.sp,
                        letterSpacing = 1.8.sp
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Cyan-to-purple animated indicator pill
        Box(
            modifier = Modifier
                .width(128.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(TikiColors.ElevatedSurface)
        ) {
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(4.dp)
                    .graphicsLayer {
                        translationX = dotPhase * 72.dp.toPx()
                    }
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(listOf(cyan, blue, purple))
                    )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(cyan)
            )
            Text(
                text = statusText,
                color = TikiColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun TikiSplashOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(420)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            TikiColors.SecondaryBackground,
                            TikiColors.DeepMidnight,
                            TikiColors.ElevatedSurface
                        )
                    )
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            TikiScannerLoadingAnimation(
                showBrandingText = true,
                statusText = "Preparing Smart Signal Engine"
            )
        }
    }
}
