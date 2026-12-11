package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppIconStyle
import com.example.data.AppLanguage
import com.example.data.HardwareDisplayInfo
import com.example.data.RefreshRateMode
import com.example.data.SpiritTheme
import com.example.data.ThemeMode
import com.example.data.UserSettings
import com.example.ui.components.GlossyGlassCard
import com.example.ui.components.GlossyLauncherIconPreview
import com.example.ui.components.GlossyPillButton
import com.example.ui.components.displayName
import com.example.ui.strings.AppStrings
import com.example.ui.theme.LocalSpiritPalette
import com.example.ui.theme.resolveSpiritPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: UserSettings,
    strings: AppStrings,
    hardwareDisplay: HardwareDisplayInfo,
    cacheNotice: String?,
    onSelectSpirit: (SpiritTheme) -> Unit,
    onSelectIconStyle: (AppIconStyle) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectRefreshRate: (RefreshRateMode) -> Unit,
    onClearCache: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalSpiritPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.glassSurfaceStrong,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold
            )

            // 1. Theme Selector (4-card grid previewing all 4 Spirits)
            SectionHeader(icon = Icons.Rounded.Palette, title = strings.themeSelectorLabel)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val spirits = SpiritTheme.entries
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SpiritThemeCard(
                        spirit = spirits[0],
                        selected = settings.spiritTheme == spirits[0],
                        language = settings.language,
                        onClick = { onSelectSpirit(spirits[0]) },
                        modifier = Modifier.weight(1f)
                    )
                    SpiritThemeCard(
                        spirit = spirits[1],
                        selected = settings.spiritTheme == spirits[1],
                        language = settings.language,
                        onClick = { onSelectSpirit(spirits[1]) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SpiritThemeCard(
                        spirit = spirits[2],
                        selected = settings.spiritTheme == spirits[2],
                        language = settings.language,
                        onClick = { onSelectSpirit(spirits[2]) },
                        modifier = Modifier.weight(1f)
                    )
                    SpiritThemeCard(
                        spirit = spirits[3],
                        selected = settings.spiritTheme == spirits[3],
                        language = settings.language,
                        onClick = { onSelectSpirit(spirits[3]) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2. App Icon Style (4 matching 3D glossy launcher icon previews)
            SectionHeader(icon = Icons.Rounded.AutoAwesome, title = strings.appIconStyleLabel)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppIconStyle.entries.forEach { style ->
                    val isSelected = settings.appIconStyle == style
                    val shape = RoundedCornerShape(16.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(
                                if (isSelected) palette.accentPrimary.copy(alpha = 0.16f)
                                else palette.glassSurface.copy(alpha = 0.35f)
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 0.8.dp,
                                color = if (isSelected) palette.accentPrimary else palette.glassBorderSubtle,
                                shape = shape
                            )
                            .clickable { onSelectIconStyle(style) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        GlossyLauncherIconPreview(style = style, size = 44.dp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = style.displayName(settings.language),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) palette.accentPrimary else palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3. Language Toggle + Multi-Language Recognition Badge
            SectionHeader(icon = Icons.Rounded.Translate, title = strings.languageLabel)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SegmentedOptionChip(
                    label = "العربية",
                    selected = settings.language == AppLanguage.ARABIC,
                    enabled = true,
                    onClick = { onSelectLanguage(AppLanguage.ARABIC) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lang_arabic_button")
                )
                SegmentedOptionChip(
                    label = "English",
                    selected = settings.language == AppLanguage.ENGLISH,
                    enabled = true,
                    onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lang_english_button")
                )
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.accentPrimary.copy(alpha = 0.12f),
                border = BorderStroke(0.8.dp, palette.accentPrimary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.multiLangBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentPrimary,
                    modifier = Modifier.padding(10.dp)
                )
            }

            // 4. Adaptive Screen Brightness / Theme Mode
            SectionHeader(icon = Icons.Rounded.Brightness6, title = strings.adaptiveBrightnessLabel)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SegmentedOptionChip(
                    label = strings.modeSystem,
                    selected = settings.themeMode == ThemeMode.SYSTEM,
                    enabled = true,
                    onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
                    modifier = Modifier.weight(1f)
                )
                SegmentedOptionChip(
                    label = strings.modeDark,
                    selected = settings.themeMode == ThemeMode.DARK,
                    enabled = true,
                    onClick = { onSelectThemeMode(ThemeMode.DARK) },
                    modifier = Modifier.weight(1f)
                )
                SegmentedOptionChip(
                    label = strings.modeLight,
                    selected = settings.themeMode == ThemeMode.LIGHT,
                    enabled = true,
                    onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                    modifier = Modifier.weight(1f)
                )
            }

            // 5. Display Refresh Rate (Auto / 120Hz / 60Hz)
            SectionHeader(
                icon = Icons.Rounded.Speed,
                title = "${strings.refreshRateLabel} (${hardwareDisplay.currentHz.toInt()}Hz / Max ${hardwareDisplay.maxSupportedHz.toInt()}Hz)"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SegmentedOptionChip(
                    label = strings.rateAuto,
                    selected = settings.refreshRateMode == RefreshRateMode.AUTO,
                    enabled = true,
                    onClick = { onSelectRefreshRate(RefreshRateMode.AUTO) },
                    modifier = Modifier.weight(1f)
                )
                SegmentedOptionChip(
                    label = strings.rate120,
                    selected = settings.refreshRateMode == RefreshRateMode.HZ_120,
                    enabled = hardwareDisplay.supports120Hz,
                    onClick = { onSelectRefreshRate(RefreshRateMode.HZ_120) },
                    modifier = Modifier.weight(1f)
                )
                SegmentedOptionChip(
                    label = strings.rate60,
                    selected = settings.refreshRateMode == RefreshRateMode.HZ_60,
                    enabled = true,
                    onClick = { onSelectRefreshRate(RefreshRateMode.HZ_60) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (!hardwareDisplay.supports120Hz) {
                Text(
                    text = strings.hardware60OnlyNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }

            // 6. Clear Cache
            GlossyPillButton(
                text = strings.clearCacheBtn,
                icon = Icons.Rounded.CleaningServices,
                onClick = onClearCache,
                accentColor = palette.accentTertiary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clear_cache_button")
            )
            if (!cacheNotice.isNullOrBlank()) {
                Text(
                    text = cacheNotice,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accentPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 7. About App (Verbatim Developer Signature & Motto)
            SectionHeader(icon = Icons.Rounded.Info, title = strings.aboutAppLabel)
            GlossyGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlow = palette.accentSecondary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "MT Sonic Radar\nV1.0 Build 0.1\nDevelopment : Majdi Tamim\nMTProducts Company ©️2027",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.aboutMotto,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    val palette = LocalSpiritPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.accentPrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SpiritThemeCard(
    spirit: SpiritTheme,
    selected: Boolean,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePalette = LocalSpiritPalette.current
    val preview = resolveSpiritPalette(spirit, isDark = activePalette.isDark)
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(preview.backgroundTop, preview.backgroundBottom)
                )
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) preview.accentPrimary else preview.glassBorderSubtle,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Brush.sweepGradient(preview.orbCoreGradient + preview.orbCoreGradient.first()))
                .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = preview.displayName(language),
            style = MaterialTheme.typography.labelLarge,
            color = preview.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SegmentedOptionChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSpiritPalette.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(
                when {
                    selected -> palette.accentPrimary.copy(alpha = 0.22f)
                    else -> palette.glassSurface.copy(alpha = 0.35f)
                }
            )
            .border(
                width = if (selected) 1.4.dp else 0.8.dp,
                color = when {
                    !enabled -> palette.textSecondary.copy(alpha = 0.25f)
                    selected -> palette.accentPrimary
                    else -> palette.glassBorderSubtle
                },
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = when {
                !enabled -> palette.textSecondary.copy(alpha = 0.45f)
                selected -> palette.accentPrimary
                else -> palette.textPrimary
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
