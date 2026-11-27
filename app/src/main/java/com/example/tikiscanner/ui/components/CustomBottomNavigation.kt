package com.example.tikiscanner.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tikiscanner.ui.navigation.TikiRoute
import com.example.tikiscanner.ui.theme.LocalReducedMotion
import com.example.tikiscanner.ui.theme.TikiColors

@Composable
fun CustomBottomNavigation(
    currentRoute: String?,
    onNavigate: (TikiRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val destinations = TikiRoute.bottomDestinations
    val selectedIndex = destinations.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val reducedMotion = LocalReducedMotion.current
    val palette = TikiColors.current
    val shape = RoundedCornerShape(28.dp)

    val shadowMod = if (palette.isLight) {
        Modifier.shadow(
            elevation = 16.dp,
            shape = shape,
            ambientColor = palette.neonBlue.copy(alpha = 0.16f),
            spotColor = palette.neonBlue.copy(alpha = 0.16f)
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .then(shadowMod)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(palette.navDockTop, palette.navDockBottom)
                    )
                )
                .border(
                    width = 0.85.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            palette.electricCyan.copy(alpha = 0.28f),
                            palette.glassBorder,
                            palette.neonBlue.copy(alpha = 0.22f)
                        )
                    ),
                    shape = shape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val itemWidth = maxWidth / destinations.size
            val itemWidthPx = with(LocalDensity.current) { itemWidth.toPx() }
            // GPU-accelerated translationX eliminates per-frame relayout for smooth 120 FPS motion
            val indicatorTranslationPx by animateFloatAsState(
                targetValue = itemWidthPx * selectedIndex,
                animationSpec = if (reducedMotion) spring(stiffness = 1000f) else spring(
                    dampingRatio = 0.78f,
                    stiffness = 460f
                ),
                label = "nav_pill_tx"
            )

            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = indicatorTranslationPx }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                palette.neonBlue.copy(alpha = if (palette.isLight) 0.14f else 0.18f),
                                palette.electricCyan.copy(alpha = if (palette.isLight) 0.08f else 0.09f)
                            )
                        )
                    )
                    .border(
                        width = 0.75.dp,
                        color = palette.neonBlue.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(22.dp)
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, dest ->
                    val selected = index == selectedIndex
                    val tint by animateColorAsState(
                        targetValue = if (selected) palette.neonBlue else palette.textSecondary,
                        label = "nav_tint"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected && !reducedMotion) 1.08f else 1f,
                        animationSpec = spring(stiffness = 480f),
                        label = "nav_icon_scale"
                    )
                    val icon = when (dest) {
                        TikiRoute.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                        TikiRoute.SCANNER -> if (selected) Icons.Rounded.CenterFocusStrong else Icons.Outlined.CenterFocusWeak
                        TikiRoute.HEATMAP -> if (selected) Icons.Rounded.Grain else Icons.Outlined.Grain
                        TikiRoute.HISTORY -> if (selected) Icons.Rounded.Timeline else Icons.Outlined.Timeline
                        else -> Icons.Rounded.Home
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onNavigate(dest) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = dest.label,
                            tint = tint,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Text(
                            text = dest.label,
                            color = if (selected) palette.textPrimary else palette.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            letterSpacing = 0.3.sp,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
