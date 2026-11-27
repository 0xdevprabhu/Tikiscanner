package com.example.tikiscanner.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tikiscanner.ui.theme.LocalReducedMotion
import com.example.tikiscanner.ui.theme.TikiColors

enum class PremiumButtonStyle {
    PRIMARY,
    SECONDARY,
    DANGER
}

@Composable
fun PremiumButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: PremiumButtonStyle = PremiumButtonStyle.PRIMARY,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val reducedMotion = LocalReducedMotion.current
    val palette = TikiColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion && enabled) 0.96f else 1f,
        animationSpec = spring(stiffness = 520f),
        label = "btn_scale"
    )

    val shape = RoundedCornerShape(18.dp)
    val bgModifier = when (style) {
        PremiumButtonStyle.PRIMARY -> Modifier.background(
            Brush.horizontalGradient(
                listOf(
                    palette.neonBlue.copy(alpha = if (enabled) 1f else 0.35f),
                    palette.electricCyan.copy(alpha = if (enabled) 0.95f else 0.35f)
                )
            )
        )
        PremiumButtonStyle.SECONDARY -> Modifier
            .background(palette.secondaryBackground.copy(alpha = if (palette.isLight) 0.95f else 0.85f))
            .border(0.85.dp, palette.glassBorder, shape)
        PremiumButtonStyle.DANGER -> Modifier
            .background(palette.signalWeak.copy(alpha = 0.14f))
            .border(0.85.dp, palette.signalWeak.copy(alpha = 0.45f), shape)
    }

    val shadowMod = if (palette.isLight && style == PremiumButtonStyle.PRIMARY && enabled) {
        Modifier.shadow(
            elevation = 10.dp,
            shape = shape,
            ambientColor = palette.neonBlue.copy(alpha = 0.25f),
            spotColor = palette.neonBlue.copy(alpha = 0.25f)
        )
    } else {
        Modifier
    }

    val contentColor = when (style) {
        PremiumButtonStyle.PRIMARY -> if (palette.isLight) Color.White else palette.deepMidnight
        PremiumButtonStyle.SECONDARY -> palette.textPrimary
        PremiumButtonStyle.DANGER -> palette.signalWeak
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(shadowMod)
            .height(48.dp)
            .clip(shape)
            .then(bgModifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled && !loading,
                onClick = onClick
            )
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = contentColor
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) contentColor else contentColor.copy(alpha = 0.5f)
            )
        )
    }
}
