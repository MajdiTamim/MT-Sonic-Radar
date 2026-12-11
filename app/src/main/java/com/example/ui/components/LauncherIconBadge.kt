package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AppIconStyle
import com.example.data.AppLanguage
import kotlin.math.cos
import kotlin.math.sin

fun AppIconStyle.displayName(language: AppLanguage): String = when (this) {
    AppIconStyle.AETHER -> if (language == AppLanguage.ARABIC) "كريستال الأثير" else "Aether Prism"
    AppIconStyle.CYBER -> if (language == AppLanguage.ARABIC) "سايبر هيكس" else "Cyber Hex"
    AppIconStyle.GALACTIC -> if (language == AppLanguage.ARABIC) "ثقب مجري" else "Cosmic Core"
    AppIconStyle.BIO -> if (language == AppLanguage.ARABIC) "قطرة زمردية" else "Bio Dew"
}

@Composable
fun GlossyLauncherIconPreview(
    style: AppIconStyle,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val bgColors = when (style) {
        AppIconStyle.AETHER -> listOf(Color(0xFF281C4D), Color(0xFF161224))
        AppIconStyle.CYBER -> listOf(Color(0xFF0B0E1D), Color(0xFF05050A))
        AppIconStyle.GALACTIC -> listOf(Color(0xFF13163B), Color(0xFF090A1A))
        AppIconStyle.BIO -> listOf(Color(0xFF102E21), Color(0xFF07140E))
    }

    val ringColors = when (style) {
        AppIconStyle.AETHER -> listOf(Color(0xFF6EE7F9), Color(0xFFC084FC), Color(0xFFF472B6), Color(0xFFFDE047))
        AppIconStyle.CYBER -> listOf(Color(0xFF00F5D4), Color(0xFFFF007F), Color(0xFF7B2CBF))
        AppIconStyle.GALACTIC -> listOf(Color(0xFF38BDF8), Color(0xFFA855F7), Color(0xFFFB923C))
        AppIconStyle.BIO -> listOf(Color(0xFF10B981), Color(0xFF34D399), Color(0xFF22D3EE))
    }

    val shape = RoundedCornerShape(size * 0.28f)
    Box(
        modifier = modifier
            .size(size)
            .shadow(8.dp, shape, ambientColor = ringColors.first(), spotColor = ringColors.first())
            .clip(shape)
            .background(Brush.linearGradient(bgColors))
            .border(1.dp, ringColors.first().copy(alpha = 0.55f), shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension * 0.36f

            // Outer glowing rings
            drawCircle(
                brush = Brush.sweepGradient(ringColors + ringColors.first()),
                radius = r,
                center = c,
                style = Stroke(width = this.size.minDimension * 0.06f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ringColors[1].copy(alpha = 0.45f), Color.Transparent),
                    center = c,
                    radius = r * 1.15f
                ),
                radius = r * 1.15f,
                center = c
            )

            // Style-specific geometric detail
            when (style) {
                AppIconStyle.CYBER -> {
                    val hexPath = Path()
                    for (i in 0 until 6) {
                        val angle = Math.toRadians((60 * i - 30).toDouble())
                        val px = c.x + (r * 0.68f * cos(angle)).toFloat()
                        val py = c.y + (r * 0.68f * sin(angle)).toFloat()
                        if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
                    }
                    hexPath.close()
                    drawPath(
                        hexPath,
                        color = ringColors.first(),
                        style = Stroke(width = this.size.minDimension * 0.045f)
                    )
                }
                else -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.9f), ringColors.first(), Color.Transparent),
                            center = Offset(c.x - r * 0.18f, c.y - r * 0.18f),
                            radius = r * 0.65f
                        ),
                        radius = r * 0.52f,
                        center = c
                    )
                }
            }

            // Central waveform bars
            val waveHeights = listOf(0.22f, 0.52f, 0.85f, 0.52f, 0.22f)
            val step = (r * 0.92f) / (waveHeights.size - 1)
            val startX = c.x - (r * 0.46f)
            waveHeights.forEachIndexed { idx, h ->
                val x = startX + idx * step
                val halfH = r * 0.42f * h
                drawLine(
                    color = Color.White,
                    start = Offset(x, c.y - halfH),
                    end = Offset(x, c.y + halfH),
                    strokeWidth = this.size.minDimension * 0.055f,
                    cap = StrokeCap.Round
                )
            }

            // Glossy top specular arc
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
                    startY = 0f,
                    endY = this.size.height * 0.45f
                ),
                radius = this.size.minDimension * 0.48f,
                center = c
            )
        }
    }
}
