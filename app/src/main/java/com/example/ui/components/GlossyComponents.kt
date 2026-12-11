package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalSpiritPalette

@Composable
fun GlossyGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    accentGlow: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalSpiritPalette.current
    val glow = accentGlow ?: palette.buttonGlow

    Box(
        modifier = modifier
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = glow,
                spotColor = glow
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.glassSurface.copy(alpha = if (palette.isDark) 0.52f else 0.90f),
                        palette.glassSurfaceStrong.copy(alpha = if (palette.isDark) 0.82f else 0.72f)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.glassBorderHighlight.copy(alpha = 0.75f),
                        palette.glassBorderSubtle.copy(alpha = 0.35f),
                        palette.glassBorderHighlight.copy(alpha = 0.25f)
                    )
                ),
                shape = shape
            )
            .drawBehind {
                // Subtle inner top specular reflection
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.55f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.42f
                    ),
                    cornerRadius = CornerRadius(48f, 48f)
                )
            },
        content = content
    )
}

@Composable
fun GlossyPillButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    accentColor: Color? = null
) {
    val palette = LocalSpiritPalette.current
    val activeAccent = accentColor ?: palette.accentPrimary
    val shape = RoundedCornerShape(20.dp)
    val interactionSource = remember { MutableInteractionSource() }

    val bgBrush = if (isActive) {
        Brush.linearGradient(
            colors = listOf(
                activeAccent.copy(alpha = 0.92f),
                palette.accentSecondary.copy(alpha = 0.88f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                palette.glassSurface.copy(alpha = if (palette.isDark) 0.60f else 0.92f),
                palette.glassSurfaceStrong.copy(alpha = if (palette.isDark) 0.85f else 0.78f)
            )
        )
    }

    val contentColor = if (isActive) {
        if (palette.isDark) Color(0xFF070914) else Color.White
    } else {
        palette.textPrimary
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .shadow(
                elevation = if (isActive) 14.dp else 8.dp,
                shape = shape,
                ambientColor = activeAccent,
                spotColor = activeAccent
            )
            .clip(shape)
            .background(bgBrush)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.innerRimGlow.copy(alpha = if (isActive) 0.9f else 0.65f),
                        activeAccent.copy(alpha = 0.35f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = activeAccent),
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isActive) contentColor else activeAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlossyIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    tint: Color? = null
) {
    val palette = LocalSpiritPalette.current
    val resolvedTint = tint ?: palette.accentPrimary
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = resolvedTint,
                spotColor = resolvedTint
            )
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        palette.glassSurface.copy(alpha = if (palette.isDark) 0.70f else 0.96f),
                        palette.glassSurfaceStrong.copy(alpha = if (palette.isDark) 0.88f else 0.82f)
                    ),
                    center = Offset(18f, 14f)
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.innerRimGlow.copy(alpha = 0.85f),
                        resolvedTint.copy(alpha = 0.45f)
                    )
                ),
                shape = CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = resolvedTint),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun GlossyDockButton(
    title: String,
    count: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color
) {
    val palette = LocalSpiritPalette.current
    val shape = RoundedCornerShape(22.dp)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .height(54.dp)
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = accentColor.copy(alpha = 0.65f),
                spotColor = accentColor.copy(alpha = 0.65f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.glassSurface.copy(alpha = if (palette.isDark) 0.62f else 0.95f),
                        palette.glassSurfaceStrong.copy(alpha = if (palette.isDark) 0.88f else 0.80f)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.innerRimGlow.copy(alpha = 0.80f),
                        accentColor.copy(alpha = 0.50f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = accentColor),
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (count > 0) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.20f),
                    border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
