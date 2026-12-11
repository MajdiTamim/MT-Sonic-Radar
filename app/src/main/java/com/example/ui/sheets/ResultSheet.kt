package com.example.ui.sheets

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.RecognitionResult
import com.example.ui.components.GlossyGlassCard
import com.example.ui.components.GlossyPillButton
import com.example.ui.strings.AppStrings
import com.example.ui.theme.LocalSpiritPalette
import java.net.URLEncoder

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResultSheet(
    result: RecognitionResult,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onDownloadClick: (RecognitionResult) -> Unit
) {
    val palette = LocalSpiritPalette.current
    val context = LocalContext.current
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
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Track Identity Header Card
            GlossyGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlow = palette.accentPrimary
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = palette.accentPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = result.platform,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.accentPrimary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.accentPrimary.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, palette.accentPrimary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "${strings.confidenceLabel}: ${result.confidence}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = result.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = result.artist,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentSecondary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (result.detectedLanguage.isNotBlank()) {
                            InfoChip(text = result.detectedLanguage, color = palette.accentTertiary)
                        }
                        if (result.isRemixOrEdited) {
                            InfoChip(
                                text = result.editStyleNote.ifBlank { strings.remixBadge },
                                color = palette.accentWarm
                            )
                        }
                        if (result.albumOrContext.isNotBlank()) {
                            InfoChip(text = result.albumOrContext, color = palette.accentPrimary)
                        }
                    }
                }
            }

            // Full Lyrics & Spoken Word Transcription Box
            GlossyGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlow = palette.accentSecondary
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Lyrics,
                                contentDescription = null,
                                tint = palette.accentSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.lyricsBoxTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = result.lyricsTranscription.ifBlank { "—" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlossyPillButton(
                            text = strings.copyLyricsBtn,
                            icon = Icons.Rounded.ContentCopy,
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(
                                    ClipData.newPlainText("Lyrics", result.lyricsTranscription)
                                )
                                Toast.makeText(context, strings.copiedToast, Toast.LENGTH_SHORT).show()
                            },
                            accentColor = palette.accentPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_lyrics_button")
                        )
                        GlossyPillButton(
                            text = strings.searchLyricsWebBtn,
                            icon = Icons.Rounded.Search,
                            onClick = {
                                val snippet = result.lyricsTranscription
                                    .lineSequence()
                                    .firstOrNull { it.isNotBlank() }
                                    ?.take(80)
                                    ?: "${result.title} ${result.artist}"
                                val q = URLEncoder.encode("$snippet lyrics", "UTF-8")
                                openExternalUrl(context, "https://www.google.com/search?q=$q")
                            },
                            accentColor = palette.accentSecondary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("search_lyrics_button")
                        )
                    }
                }
            }

            // Direct Platform Action Links
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlossyPillButton(
                    text = strings.openYoutube,
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { openExternalUrl(context, result.youtubeUrl) },
                    accentColor = palette.accentTertiary,
                    modifier = Modifier.weight(1f)
                )
                GlossyPillButton(
                    text = strings.openSpotify,
                    icon = Icons.Rounded.OpenInNew,
                    onClick = { openExternalUrl(context, result.spotifyUrl) },
                    accentColor = palette.accentPrimary,
                    modifier = Modifier.weight(1f)
                )
                GlossyPillButton(
                    text = strings.openGoogle,
                    icon = Icons.Rounded.Search,
                    onClick = { openExternalUrl(context, result.googleSearchUrl) },
                    accentColor = palette.accentSecondary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Snaptube-Style Audio Extract & Download CTA
            GlossyPillButton(
                text = strings.downloadAudioBtn,
                icon = Icons.Rounded.Download,
                onClick = { onDownloadClick(result) },
                isActive = true,
                accentColor = palette.accentPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("download_result_audio_button")
            )
        }
    }
}

@Composable
private fun InfoChip(text: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(0.7.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
