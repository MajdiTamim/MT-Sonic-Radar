package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.UserSettings
import com.example.ui.AnalysisStage
import com.example.ui.RadarUiState
import com.example.ui.components.GlossyDockButton
import com.example.ui.components.GlossyGlassCard
import com.example.ui.components.GlossyIconButton
import com.example.ui.components.GlossyLauncherIconPreview
import com.example.ui.components.GlossyPillButton
import com.example.ui.components.SonicRadarOrb
import com.example.ui.strings.AppStrings
import com.example.ui.theme.LocalSpiritPalette
import java.util.Locale

@Composable
fun MainDashboardScreen(
    settings: UserSettings,
    strings: AppStrings,
    radarState: RadarUiState,
    spectrumBars: List<Float>,
    micAmplitude: Float,
    urlInput: String,
    loadedFileName: String?,
    archiveCount: Int,
    downloadsCount: Int,
    onUrlChange: (String) -> Unit,
    onClearUrl: () -> Unit,
    onOrbClick: () -> Unit,
    onMicClick: () -> Unit,
    onPickFileClick: () -> Unit,
    onFetchAudioClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenDownloads: () -> Unit,
    onDismissError: () -> Unit
) {
    val palette = LocalSpiritPalette.current
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isListening = radarState is RadarUiState.Listening

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.backgroundTop, palette.backgroundBottom)
                )
            )
            .drawBehind {
                // Multi-layered atmospheric 3D ambient light blobs
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.accentPrimary.copy(alpha = if (palette.isDark) 0.18f else 0.22f),
                            androidx.compose.ui.graphics.Color.Transparent
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.20f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.18f, size.height * 0.20f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.accentSecondary.copy(alpha = if (palette.isDark) 0.20f else 0.18f),
                            androidx.compose.ui.graphics.Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.72f),
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.85f, size.height * 0.72f)
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. TOP HEADER BANNER (Settings Gear ALWAYS pinned top-right regardless of RTL/LTR)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        GlossyLauncherIconPreview(
                            style = settings.appIconStyle,
                            size = 40.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.accentPrimary.copy(alpha = 0.14f),
                                border = BorderStroke(0.7.dp, palette.accentPrimary.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = strings.buildBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentPrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    GlossyIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = strings.settingsTitle,
                        onClick = onOpenSettings,
                        tint = palette.accentPrimary,
                        modifier = Modifier.testTag("settings_button")
                    )
                }
            }

            // 2. CENTER HERO ZONE: Massive 3D Glossy LISTEN Radar Orb
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val orbSize = minOf(maxWidth * 0.68f, maxHeight * 0.72f)
                    .coerceIn(176.dp, 272.dp)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    SonicRadarOrb(
                        orbSize = orbSize,
                        radarState = radarState,
                        spectrumBars = spectrumBars,
                        micAmplitude = micAmplitude,
                        refreshRateMode = settings.refreshRateMode,
                        listenLabel = strings.listenOrbLabel,
                        listeningLabel = strings.listeningOrbLabel,
                        analyzingLabel = strings.analyzingLabel,
                        onClick = onOrbClick,
                        modifier = Modifier.testTag("listen_orb_button")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val statusText = when (radarState) {
                        is RadarUiState.Idle -> strings.readyStatus
                        is RadarUiState.Listening -> {
                            val secStr = String.format(Locale.US, "%.1fs", radarState.elapsedSeconds)
                            "${strings.tapToStopHint} ($secStr)"
                        }
                        is RadarUiState.Analyzing -> when (radarState.stage) {
                            AnalysisStage.CAPTURING_FILE -> strings.capturingFileStatus
                            AnalysisStage.INSPECTING_URL -> strings.inspectingUrlStatus
                            AnalysisStage.AI_RECOGNIZING -> strings.aiRecognizingStatus
                        }
                        is RadarUiState.Success -> "${radarState.result.title} • ${radarState.result.artist}"
                        is RadarUiState.Error -> radarState.message
                    }

                    val isError = radarState is RadarUiState.Error
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isError) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                        } else {
                            palette.glassSurface.copy(alpha = if (palette.isDark) 0.45f else 0.75f)
                        },
                        border = BorderStroke(
                            0.8.dp,
                            if (isError) MaterialTheme.colorScheme.error else palette.glassBorderSubtle
                        ),
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .then(
                                if (isError) Modifier.clickable { onDismissError() } else Modifier
                            )
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isError) MaterialTheme.colorScheme.onErrorContainer else palette.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // 3. INPUT & ACTION BAR (URL Pill + 3 Glossy Action Pills)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!loadedFileName.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.accentSecondary.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, palette.accentSecondary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AudioFile,
                                contentDescription = null,
                                tint = palette.accentSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = loadedFileName,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.clearLabel,
                                tint = palette.textSecondary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onClearUrl() }
                            )
                        }
                    }
                }

                // Glassmorphic URL Input Pill
                GlossyGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(27.dp),
                    accentGlow = palette.accentPrimary
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (urlInput.isEmpty()) {
                                Text(
                                    text = strings.urlPlaceholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = urlInput,
                                onValueChange = onUrlChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = palette.textPrimary
                                ),
                                cursorBrush = SolidColor(palette.accentPrimary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        keyboardController?.hide()
                                        onFetchAudioClick()
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("url_input_field")
                            )
                        }
                        if (urlInput.isNotEmpty()) {
                            IconButton(
                                onClick = onClearUrl,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("clear_url_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.clearLabel,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val clip = cm?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                    if (clip.isNotBlank()) {
                                        onUrlChange(clip.trim())
                                    }
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("paste_url_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = strings.pasteLabel,
                                    tint = palette.accentPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Integrated Quick-Action 3D Glossy Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlossyPillButton(
                        text = strings.micListenBtn,
                        icon = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        onClick = onMicClick,
                        isActive = isListening,
                        accentColor = palette.accentPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mic_listen_button")
                    )
                    GlossyPillButton(
                        text = strings.studioFileBtn,
                        icon = Icons.Rounded.FolderOpen,
                        onClick = onPickFileClick,
                        accentColor = palette.accentSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studio_file_button")
                    )
                    GlossyPillButton(
                        text = strings.fetchAudioBtn,
                        icon = Icons.Rounded.Download,
                        onClick = {
                            keyboardController?.hide()
                            onFetchAudioClick()
                        },
                        accentColor = palette.accentTertiary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fetch_audio_button")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4. BOTTOM DOCK (Archive & Downloads triggers)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlossyDockButton(
                    title = strings.archiveTab,
                    count = archiveCount,
                    icon = Icons.Rounded.History,
                    onClick = onOpenArchive,
                    accentColor = palette.accentPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("archive_dock_button")
                )
                GlossyDockButton(
                    title = strings.downloadsTab,
                    count = downloadsCount,
                    icon = Icons.Rounded.Download,
                    onClick = onOpenDownloads,
                    accentColor = palette.accentSecondary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("downloads_dock_button")
                )
            }
        }
    }
}
