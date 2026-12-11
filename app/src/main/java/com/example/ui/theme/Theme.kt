package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.example.data.AppLanguage
import com.example.data.SpiritTheme
import com.example.data.ThemeMode

@Composable
fun SonicRadarTheme(
    spiritTheme: SpiritTheme = SpiritTheme.AETHER_WAVE,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    language: AppLanguage = AppLanguage.ARABIC,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> when (spiritTheme) {
            // Neon Cyber-Pulse & Galactic Singularity feel best in dark by default when system is neutral,
            // while still honoring system theme mode explicitly.
            SpiritTheme.AETHER_WAVE,
            SpiritTheme.NEON_CYBER_PULSE,
            SpiritTheme.GALACTIC_SINGULARITY,
            SpiritTheme.BIO_ORGANIC_ECHO -> systemDark
        }
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val palette = resolveSpiritPalette(spiritTheme, isDark = useDark)
    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = palette.accentPrimary,
            secondary = palette.accentSecondary,
            tertiary = palette.accentTertiary,
            background = palette.backgroundTop,
            surface = palette.glassSurfaceStrong,
            onPrimary = palette.backgroundTop,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary
        )
    } else {
        lightColorScheme(
            primary = palette.accentPrimary,
            secondary = palette.accentSecondary,
            tertiary = palette.accentTertiary,
            background = palette.backgroundTop,
            surface = palette.glassSurfaceStrong,
            onPrimary = palette.glassSurfaceStrong,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary
        )
    }

    CompositionLocalProvider(LocalSpiritPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildSonicTypography(isArabic = language == AppLanguage.ARABIC),
            content = content
        )
    }
}
