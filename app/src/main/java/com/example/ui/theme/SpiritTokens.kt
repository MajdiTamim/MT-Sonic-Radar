package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.AppLanguage
import com.example.data.SpiritTheme

@Immutable
data class SpiritPalette(
    val spirit: SpiritTheme,
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorderHighlight: Color,
    val glassBorderSubtle: Color,
    val innerRimGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val orbCoreGradient: List<Color>,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val accentTertiary: Color,
    val accentWarm: Color,
    val buttonGlow: Color
) {
    fun displayName(language: AppLanguage): String = when (spirit) {
        SpiritTheme.AETHER_WAVE -> if (language == AppLanguage.ARABIC) "موجة الأثير" else "Aether Wave"
        SpiritTheme.NEON_CYBER_PULSE -> if (language == AppLanguage.ARABIC) "نبض سايبر نيون" else "Neon Cyber-Pulse"
        SpiritTheme.GALACTIC_SINGULARITY -> if (language == AppLanguage.ARABIC) "التفرّد المجري" else "Galactic Singularity"
        SpiritTheme.BIO_ORGANIC_ECHO -> if (language == AppLanguage.ARABIC) "الصدى الحيوي" else "Bio-Organic Echo"
    }
}

fun resolveSpiritPalette(spirit: SpiritTheme, isDark: Boolean): SpiritPalette = when (spirit) {
    SpiritTheme.AETHER_WAVE -> if (isDark) {
        SpiritPalette(
            spirit = spirit,
            isDark = true,
            backgroundTop = Color(0xFF161224),
            backgroundBottom = Color(0xFF1F1836),
            glassSurface = Color(0x38FFFFFF),
            glassSurfaceStrong = Color(0xFF231D3B),
            glassBorderHighlight = Color(0xCCFFFFFF),
            glassBorderSubtle = Color(0x44C084FC),
            innerRimGlow = Color(0xCCFFFFFF),
            textPrimary = Color(0xFFF8F6FF),
            textSecondary = Color(0xFFCBBEE6),
            orbCoreGradient = listOf(
                Color(0xFF6EE7F9),
                Color(0xFFC084FC),
                Color(0xFFF472B6),
                Color(0xFFFDE047)
            ),
            accentPrimary = Color(0xFF6EE7F9),
            accentSecondary = Color(0xFFC084FC),
            accentTertiary = Color(0xFFF472B6),
            accentWarm = Color(0xFFFDE047),
            buttonGlow = Color(0x66C084FC)
        )
    } else {
        SpiritPalette(
            spirit = spirit,
            isDark = false,
            backgroundTop = Color(0xFFF4F0FF),
            backgroundBottom = Color(0xFFE9E2FF),
            glassSurface = Color(0x99FFFFFF),
            glassSurfaceStrong = Color(0xFFFAF8FF),
            glassBorderHighlight = Color(0xFFFFFFFF),
            glassBorderSubtle = Color(0x66C084FC),
            innerRimGlow = Color(0xE6FFFFFF),
            textPrimary = Color(0xFF1B1530),
            textSecondary = Color(0xFF5A4E7A),
            orbCoreGradient = listOf(
                Color(0xFF6EE7F9),
                Color(0xFFC084FC),
                Color(0xFFF472B6),
                Color(0xFFFDE047)
            ),
            accentPrimary = Color(0xFF06B6D4),
            accentSecondary = Color(0xFF9333EA),
            accentTertiary = Color(0xFFEC4899),
            accentWarm = Color(0xFFEAB308),
            buttonGlow = Color(0x55C084FC)
        )
    }

    SpiritTheme.NEON_CYBER_PULSE -> if (isDark) {
        SpiritPalette(
            spirit = spirit,
            isDark = true,
            backgroundTop = Color(0xFF05050A),
            backgroundBottom = Color(0xFF0D0819),
            glassSurface = Color(0x40121426),
            glassSurfaceStrong = Color(0xFF0F101E),
            glassBorderHighlight = Color(0xFF00F5D4),
            glassBorderSubtle = Color(0x88FF007F),
            innerRimGlow = Color(0xCC00F5D4),
            textPrimary = Color(0xFFF4FCFF),
            textSecondary = Color(0xFFA7B8D0),
            orbCoreGradient = listOf(
                Color(0xFF00F5D4),
                Color(0xFF7B2CBF),
                Color(0xFFFF007F),
                Color(0xFF00F5D4)
            ),
            accentPrimary = Color(0xFF00F5D4),
            accentSecondary = Color(0xFFFF007F),
            accentTertiary = Color(0xFF7B2CBF),
            accentWarm = Color(0xFF38BDF8),
            buttonGlow = Color(0x7700F5D4)
        )
    } else {
        SpiritPalette(
            spirit = spirit,
            isDark = false,
            backgroundTop = Color(0xFFEEF4FF),
            backgroundBottom = Color(0xFFE5DBFF),
            glassSurface = Color(0xAAFFFFFF),
            glassSurfaceStrong = Color(0xFFF7F9FF),
            glassBorderHighlight = Color(0xFF00C8B0),
            glassBorderSubtle = Color(0x77FF007F),
            innerRimGlow = Color(0xFFFFFFFF),
            textPrimary = Color(0xFF0B0C18),
            textSecondary = Color(0xFF474E6B),
            orbCoreGradient = listOf(
                Color(0xFF00F5D4),
                Color(0xFF7B2CBF),
                Color(0xFFFF007F),
                Color(0xFF00F5D4)
            ),
            accentPrimary = Color(0xFF00BFA5),
            accentSecondary = Color(0xFFE60073),
            accentTertiary = Color(0xFF7B2CBF),
            accentWarm = Color(0xFF0284C7),
            buttonGlow = Color(0x5500F5D4)
        )
    }

    SpiritTheme.GALACTIC_SINGULARITY -> if (isDark) {
        SpiritPalette(
            spirit = spirit,
            isDark = true,
            backgroundTop = Color(0xFF090A1A),
            backgroundBottom = Color(0xFF14112B),
            glassSurface = Color(0x40181C3A),
            glassSurfaceStrong = Color(0xFF12142B),
            glassBorderHighlight = Color(0xAA38BDF8),
            glassBorderSubtle = Color(0x66A855F7),
            innerRimGlow = Color(0xBB38BDF8),
            textPrimary = Color(0xFFF1F6FF),
            textSecondary = Color(0xFFB3C0E0),
            orbCoreGradient = listOf(
                Color(0xFF38BDF8),
                Color(0xFFA855F7),
                Color(0xFFFB923C),
                Color(0xFF090A1A)
            ),
            accentPrimary = Color(0xFF38BDF8),
            accentSecondary = Color(0xFFA855F7),
            accentTertiary = Color(0xFFFB923C),
            accentWarm = Color(0xFFFBBF24),
            buttonGlow = Color(0x6638BDF8)
        )
    } else {
        SpiritPalette(
            spirit = spirit,
            isDark = false,
            backgroundTop = Color(0xFFF0F5FF),
            backgroundBottom = Color(0xFFE8E2FA),
            glassSurface = Color(0xAAFFFFFF),
            glassSurfaceStrong = Color(0xFFF8FAFF),
            glassBorderHighlight = Color(0xFFFFFFFF),
            glassBorderSubtle = Color(0x6638BDF8),
            innerRimGlow = Color(0xFFFFFFFF),
            textPrimary = Color(0xFF0F132B),
            textSecondary = Color(0xFF495273),
            orbCoreGradient = listOf(
                Color(0xFF38BDF8),
                Color(0xFFA855F7),
                Color(0xFFFB923C),
                Color(0xFF1E1B4B)
            ),
            accentPrimary = Color(0xFF0284C7),
            accentSecondary = Color(0xFF9333EA),
            accentTertiary = Color(0xFFEA580C),
            accentWarm = Color(0xFFD97706),
            buttonGlow = Color(0x5538BDF8)
        )
    }

    SpiritTheme.BIO_ORGANIC_ECHO -> if (isDark) {
        SpiritPalette(
            spirit = spirit,
            isDark = true,
            backgroundTop = Color(0xFF0D1B14),
            backgroundBottom = Color(0xFF07231C),
            glassSurface = Color(0x40163326),
            glassSurfaceStrong = Color(0xFF10241A),
            glassBorderHighlight = Color(0xAA34D399),
            glassBorderSubtle = Color(0x6622D3EE),
            innerRimGlow = Color(0xCC34D399),
            textPrimary = Color(0xFFECFFF5),
            textSecondary = Color(0xFFA2D6BE),
            orbCoreGradient = listOf(
                Color(0xFF10B981),
                Color(0xFF34D399),
                Color(0xFF22D3EE),
                Color(0xFF059669)
            ),
            accentPrimary = Color(0xFF34D399),
            accentSecondary = Color(0xFF22D3EE),
            accentTertiary = Color(0xFF10B981),
            accentWarm = Color(0xFFA7F3D0),
            buttonGlow = Color(0x6610B981)
        )
    } else {
        SpiritPalette(
            spirit = spirit,
            isDark = false,
            backgroundTop = Color(0xFFEBF5EE),
            backgroundBottom = Color(0xFFDDF3EB),
            glassSurface = Color(0xAAFFFFFF),
            glassSurfaceStrong = Color(0xFFF5FCF8),
            glassBorderHighlight = Color(0xFFFFFFFF),
            glassBorderSubtle = Color(0x6610B981),
            innerRimGlow = Color(0xFFFFFFFF),
            textPrimary = Color(0xFF0A2418),
            textSecondary = Color(0xFF386350),
            orbCoreGradient = listOf(
                Color(0xFF10B981),
                Color(0xFF34D399),
                Color(0xFF22D3EE),
                Color(0xFF047857)
            ),
            accentPrimary = Color(0xFF059669),
            accentSecondary = Color(0xFF0891B2),
            accentTertiary = Color(0xFF10B981),
            accentWarm = Color(0xFF14B8A6),
            buttonGlow = Color(0x5510B981)
        )
    }
}

val LocalSpiritPalette = staticCompositionLocalOf {
    resolveSpiritPalette(SpiritTheme.AETHER_WAVE, isDark = true)
}
