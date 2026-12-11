package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.data.AppLanguage
import com.example.ui.ActiveSheet
import com.example.ui.RadarUiState
import com.example.ui.SonicRadarViewModel
import com.example.ui.screens.MainDashboardScreen
import com.example.ui.sheets.ArchiveSheet
import com.example.ui.sheets.DownloadsSheet
import com.example.ui.sheets.ResultSheet
import com.example.ui.sheets.SettingsSheet
import com.example.ui.strings.stringsFor
import com.example.ui.theme.SonicRadarTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SonicRadarViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        runCatching { enableEdgeToEdge() }

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val radarState by viewModel.radarState.collectAsStateWithLifecycle()
            val activeSheet by viewModel.activeSheet.collectAsStateWithLifecycle()
            val spectrumBars by viewModel.spectrumBars.collectAsStateWithLifecycle()
            val micAmplitude by viewModel.micAmplitude.collectAsStateWithLifecycle()
            val urlInput by viewModel.urlInput.collectAsStateWithLifecycle()
            val loadedFileName by viewModel.loadedLocalName.collectAsStateWithLifecycle()
            val archiveList by viewModel.archiveList.collectAsStateWithLifecycle()
            val downloadsList by viewModel.downloadsList.collectAsStateWithLifecycle()
            val hardwareDisplay by viewModel.hardwareDisplay.collectAsStateWithLifecycle()
            val cacheNotice by viewModel.cacheNotice.collectAsStateWithLifecycle()
            val downloadToast by viewModel.downloadToast.collectAsStateWithLifecycle()
            val playingDownloadId by viewModel.playingDownloadId.collectAsStateWithLifecycle()

            val strings = stringsFor(settings.language)
            val layoutDirection = if (settings.language == AppLanguage.ARABIC) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }

            LaunchedEffect(Unit) {
                viewModel.refreshDisplayCapabilities(this@MainActivity)
                viewModel.handleIncomingShareIntent(intent)
            }

            LaunchedEffect(downloadToast) {
                downloadToast?.let { msg ->
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
                    viewModel.dismissDownloadToast()
                }
            }

            val micPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    viewModel.startOrStopMicListen()
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        strings.micPermissionNeeded,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            val filePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    viewModel.analyzeLocalMediaUri(uri)
                }
            }

            fun requestMicAndListen() {
                val granted = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    viewModel.startOrStopMicListen()
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }

            SonicRadarTheme(
                spiritTheme = settings.spiritTheme,
                themeMode = settings.themeMode,
                language = settings.language
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    MainDashboardScreen(
                        settings = settings,
                        strings = strings,
                        radarState = radarState,
                        spectrumBars = spectrumBars,
                        micAmplitude = micAmplitude,
                        urlInput = urlInput,
                        loadedFileName = loadedFileName,
                        archiveCount = archiveList.size,
                        downloadsCount = downloadsList.size,
                        onUrlChange = viewModel::updateUrlInput,
                        onClearUrl = viewModel::clearUrlInput,
                        onOrbClick = {
                            if (urlInput.isNotBlank() && radarState !is RadarUiState.Listening) {
                                viewModel.analyzeAndFetchUrl()
                            } else {
                                requestMicAndListen()
                            }
                        },
                        onMicClick = { requestMicAndListen() },
                        onPickFileClick = {
                            filePickerLauncher.launch(arrayOf("audio/*", "video/*"))
                        },
                        onFetchAudioClick = { viewModel.analyzeAndFetchUrl() },
                        onOpenSettings = { viewModel.openSheet(ActiveSheet.SETTINGS) },
                        onOpenArchive = { viewModel.openSheet(ActiveSheet.ARCHIVE) },
                        onOpenDownloads = { viewModel.openSheet(ActiveSheet.DOWNLOADS) },
                        onDismissError = viewModel::clearErrorToIdle
                    )

                    when (activeSheet) {
                        ActiveSheet.RESULT -> {
                            val success = radarState as? RadarUiState.Success
                            if (success != null) {
                                ResultSheet(
                                    result = success.result,
                                    strings = strings,
                                    onDismiss = viewModel::dismissSheet,
                                    onDownloadClick = viewModel::downloadAudioFromResult
                                )
                            }
                        }
                        ActiveSheet.SETTINGS -> {
                            SettingsSheet(
                                settings = settings,
                                strings = strings,
                                hardwareDisplay = hardwareDisplay,
                                cacheNotice = cacheNotice,
                                onSelectSpirit = viewModel::setSpiritTheme,
                                onSelectIconStyle = viewModel::setAppIconStyle,
                                onSelectLanguage = viewModel::setLanguage,
                                onSelectThemeMode = viewModel::setThemeMode,
                                onSelectRefreshRate = { mode ->
                                    viewModel.setRefreshRateMode(this@MainActivity, mode)
                                },
                                onClearCache = viewModel::clearAppCache,
                                onDismiss = {
                                    viewModel.dismissCacheNotice()
                                    viewModel.dismissSheet()
                                }
                            )
                        }
                        ActiveSheet.ARCHIVE -> {
                            ArchiveSheet(
                                items = archiveList,
                                strings = strings,
                                onOpenItem = viewModel::openArchivedResult,
                                onDeleteItem = viewModel::deleteArchiveItem,
                                onDismiss = viewModel::dismissSheet
                            )
                        }
                        ActiveSheet.DOWNLOADS -> {
                            DownloadsSheet(
                                items = downloadsList,
                                playingId = playingDownloadId,
                                strings = strings,
                                onTogglePlay = viewModel::togglePlayDownload,
                                onDeleteItem = viewModel::deleteDownloadItem,
                                onDismiss = viewModel::dismissSheet
                            )
                        }
                        ActiveSheet.NONE -> Unit
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIncomingShareIntent(intent)
    }
}
