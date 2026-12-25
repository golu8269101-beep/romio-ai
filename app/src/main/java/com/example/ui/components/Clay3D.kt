package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.RomioThemeTokens

/**
 * Ambient pastel-purple and pink 3D orb gradient backdrop shared across Romio AI screens.
 */
@Composable
fun RomioBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = RomioThemeTokens.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.bgTop, colors.bgMid, colors.bgBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Top-left dreamy violet orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.orbPurple, Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.12f),
                    radius = w * 0.58f
                ),
                radius = w * 0.58f,
                center = Offset(w * 0.14f, h * 0.12f)
            )
            // Upper-right bubblegum pink orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.orbPink, Color.Transparent),
                    center = Offset(w * 0.9f, h * 0.22f),
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = Offset(w * 0.9f, h * 0.22f)
            )
            // Lower-left soft magenta glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.orbPink.copy(alpha = colors.orbPink.alpha * 0.7f), Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.85f),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(w * 0.18f, h * 0.85f)
            )
            // Subtle bottom-right lavender orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.orbPurple.copy(alpha = colors.orbPurple.alpha * 0.65f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.92f),
                    radius = w * 0.45f
                ),
                radius = w * 0.45f,
                center = Offset(w * 0.88f, h * 0.92f)
            )
        }
        content()
    }
}

/**
 * Plush 3D clay-style card with thick bottom bevel lip, soft tinted shadow, and subtle top sheen.
 */
@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    bevelDepth: Dp = 5.dp,
    surfaceColor: Color = RomioThemeTokens.colors.cardSurface,
    bevelColor: Color = RomioThemeTokens.colors.cardBevel,
    borderColor: Color = RomioThemeTokens.colors.cardBorder,
    gradient: Brush? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val colors = RomioThemeTokens.colors
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.55f),
        label = "clay_card_scale"
    )
    val pressOffset by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 3f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.6f),
        label = "clay_card_offset"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = pressOffset * density
            }
            .drawBehind {
                val r = cornerRadius.toPx()
                val bevel = bevelDepth.toPx()
                // Soft ambient drop shadow
                drawRoundRect(
                    color = colors.cardShadow,
                    topLeft = Offset(0f, bevel + 4.dp.toPx()),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(r, r)
                )
                // Solid 3D bottom bevel lip
                drawRoundRect(
                    color = bevelColor,
                    topLeft = Offset(0f, bevel),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(r, r)
                )
            }
            .clip(shape)
            .then(
                if (gradient != null) Modifier.background(gradient)
                else Modifier.background(surfaceColor)
            )
            .border(width = 1.dp, color = borderColor.copy(alpha = 0.85f), shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                        onClick = onClick
                    )
                } else Modifier
            )
            .drawBehind {
                // Glossy top specular ribbon
                val r = cornerRadius.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(colors.glossHighlight, Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.34f
                    ),
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), size.height * 0.34f),
                    cornerRadius = CornerRadius(r, r)
                )
            }
            .padding(contentPadding),
        content = content
    )
}

/**
 * Tactile glossy 3D pill button with press-down bevel animation.
 */
@Composable
fun Clay3DButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = 24.dp,
    bevelDepth: Dp = 5.dp,
    gradStart: Color = RomioThemeTokens.colors.primaryGradStart,
    gradEnd: Color = RomioThemeTokens.colors.primaryGradEnd,
    bevelColor: Color = RomioThemeTokens.colors.primaryBevel,
    contentColor: Color = Color.White,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val translateY by animateFloatAsState(
        targetValue = if (isPressed && enabled) bevelDepth.value * 0.65f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh, dampingRatio = 0.6f),
        label = "clay_btn_y"
    )
    val activeAlpha = if (enabled) 1f else 0.52f

    Box(
        modifier = modifier
            .heightIn(min = 50.dp)
            .graphicsLayer {
                alpha = activeAlpha
                translationY = translateY * density
            }
            .drawBehind {
                val r = cornerRadius.toPx()
                val bevel = bevelDepth.toPx()
                val remainingBevel = (bevel - translateY * density).coerceAtLeast(1f)
                drawRoundRect(
                    color = bevelColor.copy(alpha = 0.35f),
                    topLeft = Offset(0f, remainingBevel + 5.dp.toPx()),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(r, r)
                )
                drawRoundRect(
                    color = bevelColor,
                    topLeft = Offset(0f, remainingBevel),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(r, r)
                )
            }
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(gradStart, gradEnd),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.38f),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.25f)),
                onClick = onClick
            )
            .drawBehind {
                val r = cornerRadius.toPx()
                // Glossy top-half bubble highlight
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.52f
                    ),
                    topLeft = Offset(2.dp.toPx(), 1.dp.toPx()),
                    size = Size(size.width - 4.dp.toPx(), size.height * 0.5f),
                    cornerRadius = CornerRadius(r, r)
                )
            }
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}
