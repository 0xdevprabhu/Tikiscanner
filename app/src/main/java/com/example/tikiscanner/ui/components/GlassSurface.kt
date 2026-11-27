package com.example.tikiscanner.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.tikiscanner.ui.theme.TikiColors

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    accentTint: Color? = null,
    elevated: Boolean = false,
    borderWidth: Dp = 0.85.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = TikiColors.current
    val topFill = if (elevated) palette.secondaryBackground else palette.glassFillTop
    val bottomFill = if (elevated) palette.glassFillBottom else palette.glassFillBottom

    val borderBrush = if (accentTint != null) {
        Brush.linearGradient(
            colors = listOf(
                accentTint.copy(alpha = if (palette.isLight) 0.40f else 0.36f),
                palette.hairlineDivider,
                accentTint.copy(alpha = 0.12f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                palette.glassBorder,
                palette.hairlineDivider,
                palette.glassBorder.copy(alpha = 0.5f)
            )
        )
    }

    val shadowMod = if (palette.isLight) {
        val shadowColor = (accentTint ?: palette.neonBlue).copy(alpha = if (elevated) 0.14f else 0.08f)
        Modifier.shadow(
            elevation = if (elevated) 14.dp else 8.dp,
            shape = shape,
            ambientColor = shadowColor,
            spotColor = shadowColor
        )
    } else {
        Modifier
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(shadowMod)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topFill, bottomFill)))
            .border(width = borderWidth, brush = borderBrush, shape = shape)
            .then(clickableModifier),
        content = content
    )
}
