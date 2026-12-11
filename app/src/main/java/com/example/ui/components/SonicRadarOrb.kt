package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.RefreshRateMode
import com.example.data.SpiritTheme
import com.example.ui.RadarUiState
import com.example.ui.theme.LocalSpiritPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SonicRadarOrb(
    orbSize: Dp,
    radarState: RadarUiState,
    spectrumBars: List<Float>,
    micAmplitude: Float,
    refreshRateMode: RefreshRateMode,
    listenLabel: String,
    listeningLabel: String,
    analyzingLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSpiritPalette.current
    val isListening = radarState is RadarUiState.Listening
    val isAnalyzing = radarState is RadarUiState.Analyzing
    val speedScale = when (refreshRateMode) {
        RefreshRateMode.HZ_120 -> 0.85f
        RefreshRateMode.HZ_60 -> 1.1f
        RefreshRateMode.AUTO -> 1.0f
    }

    val infiniteTransition = rememberInfiniteTransition(label = "orb_anim")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (if (isListening || isAnalyzing) 3200 else 9000 * speedScale).toInt(),
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )

    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isListening) 1100 else 2400,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    val reactiveScale by animateFloatAsState(
        targetValue = if (isListening) 1f + (micAmplitude * 0.14f) else if (isAnalyzing) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "reactive_scale"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier.size(orbSize),
        contentAlignment = Alignment.Center
    ) {
        // Multi-layered 3D Canvas rings, spectrum, and spirit shader
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.33f * reactiveScale

            // 1. Expanding concentric radar waves
            for (ring in 0..2) {
                val offsetPhase = (pulsePhase + ring * 0.33f) % 1f
                val ringRadius = baseRadius * (1.05f + offsetPhase * 0.45f)
                val alpha = (1f - offsetPhase) * if (isListening || isAnalyzing) 0.55f else 0.25f
                drawCircle(
                    brush = Brush.sweepGradient(palette.orbCoreGradient + palette.orbCoreGradient.first()),
                    radius = ringRadius,
                    center = center,
                    alpha = alpha,
                    style = Stroke(width = if (isListening) 3.5f else 2.2f)
                )
            }

            // 2. Real-time 24-band audio spectrum halo around the orb
            val barCount = spectrumBars.size.coerceAtLeast(24)
            for (i in 0 until barCount) {
                val angleRad = (2.0 * PI * i / barCount) + Math.toRadians(spinAngle.toDouble() * 0.4)
                val barLevel = if (isListening) {
                    spectrumBars[i % spectrumBars.size]
                } else {
                    0.14f + 0.10f * sin((pulsePhase * 2f * PI + i * 0.6).toDouble()).toFloat()
                }
                val startR = baseRadius * 1.04f
                val endR = startR + (baseRadius * 0.28f * barLevel)
                val p1 = Offset(
                    center.x + (startR * cos(angleRad)).toFloat(),
                    center.y + (startR * sin(angleRad)).toFloat()
                )
                val p2 = Offset(
                    center.x + (endR * cos(angleRad)).toFloat(),
                    center.y + (endR * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = palette.orbCoreGradient[i % palette.orbCoreGradient.size]
                        .copy(alpha = if (isListening) 0.88f else 0.42f),
                    start = p1,
                    end = p2,
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }

            // 3. Outer ambient subsurface halo glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accentPrimary.copy(alpha = if (isListening) 0.55f else 0.32f),
                        palette.accentSecondary.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.48f
                ),
                radius = baseRadius * 1.48f,
                center = center
            )

            // 4. Spirit-specific 3D sphere / holographic core
            rotate(degrees = spinAngle, pivot = center) {
                when (palette.spirit) {
                    SpiritTheme.AETHER_WAVE -> {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = palette.orbCoreGradient + palette.orbCoreGradient.first(),
                                center = center
                            ),
                            radius = baseRadius,
                            center = center
                        )
                    }
                    SpiritTheme.NEON_CYBER_PULSE -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF140D2A),
                                    Color(0xFF070712)
                                ),
                                center = center,
                                radius = baseRadius
                            ),
                            radius = baseRadius,
                            center = center
                        )
                        val hex = Path()
                        for (i in 0 until 6) {
                            val ang = Math.toRadians((60 * i).toDouble())
                            val px = center.x + (baseRadius * 0.82f * cos(ang)).toFloat()
                            val py = center.y + (baseRadius * 0.82f * sin(ang)).toFloat()
                            if (i == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
                        }
                        hex.close()
                        drawPath(
                            path = hex,
                            brush = Brush.linearGradient(palette.orbCoreGradient),
                            style = Stroke(width = 6f)
                        )
                        drawCircle(
                            brush = Brush.sweepGradient(palette.orbCoreGradient + palette.orbCoreGradient.first()),
                            radius = baseRadius,
                            center = center,
                            style = Stroke(width = 5f)
                        )
                    }
                    SpiritTheme.GALACTIC_SINGULARITY -> {
                        // Swirling accretion ring
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    palette.accentPrimary,
                                    palette.accentSecondary,
                                    palette.accentTertiary,
                                    palette.accentPrimary
                                ),
                                center = center
                            ),
                            radius = baseRadius * 1.03f,
                            center = center,
                            style = Stroke(width = 16f)
                        )
                        // Obsidian event horizon core
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF04050E),
                                    Color(0xFF10132E),
                                    palette.accentSecondary.copy(alpha = 0.65f)
                                ),
                                center = center,
                                radius = baseRadius * 0.92f
                            ),
                            radius = baseRadius * 0.92f,
                            center = center
                        )
                    }
                    SpiritTheme.BIO_ORGANIC_ECHO -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    palette.accentSecondary.copy(alpha = 0.85f),
                                    palette.accentTertiary.copy(alpha = 0.92f),
                                    Color(0xFF063826)
                                ),
                                center = Offset(center.x - baseRadius * 0.25f, center.y - baseRadius * 0.25f),
                                radius = baseRadius * 1.25f
                            ),
                            radius = baseRadius,
                            center = center
                        )
                        // Bioluminescent organic veins
                        for (v in 0..2) {
                            val angle = Math.toRadians((v * 120.0))
                            val pEnd = Offset(
                                center.x + (baseRadius * 0.78f * cos(angle)).toFloat(),
                                center.y + (baseRadius * 0.78f * sin(angle)).toFloat()
                            )
                            drawLine(
                                color = Color(0xFFA7F3D0).copy(alpha = 0.55f),
                                start = center,
                                end = pEnd,
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }

            // 5. Milky frosted glass inner rim + crisp 3D top specular crescent
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.innerRimGlow.copy(alpha = 0.35f),
                        palette.innerRimGlow.copy(alpha = 0.78f)
                    ),
                    center = center,
                    radius = baseRadius
                ),
                radius = baseRadius,
                center = center,
                style = Stroke(width = 4.5f)
            )
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.52f),
                        Color.White.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    startY = center.y - baseRadius,
                    endY = center.y + baseRadius * 0.1f
                ),
                radius = baseRadius * 0.88f,
                center = Offset(center.x, center.y - baseRadius * 0.08f)
            )
        }

        // Interactive circular touch target matching the core orb
        Box(
            modifier = Modifier
                .size(orbSize * 0.66f)
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = Color.White),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = when {
                        isListening -> Icons.Rounded.GraphicEq
                        isAnalyzing -> Icons.Rounded.Radar
                        else -> Icons.Rounded.Mic
                    },
                    contentDescription = listenLabel,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        isListening -> listeningLabel
                        isAnalyzing -> analyzingLabel
                        else -> listenLabel
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
