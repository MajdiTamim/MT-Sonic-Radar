package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.SonicAiEngine
import com.example.audio.AudioCaptureEngine
import com.example.audio.DisplayRefreshController
import com.example.audio.MediaIntelligenceService
import com.example.data.AppIconStyle
import com.example.data.AppLanguage
import com.example.data.DownloadStatus
import com.example.data.HardwareDisplayInfo
import com.example.data.RecognitionResult
import com.example.data.RefreshRateMode
import com.example.data.SettingsRepository
import com.example.data.SpiritTheme
import com.example.data.ThemeMode
import com.example.data.UserSettings
import com.example.data.local.AppDatabase
import com.example.data.local.ArchiveEntity
import com.example.data.local.DownloadEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private const val TAG = "SonicRadarVM"

sealed interface RadarUiState {
    data object Idle : RadarUiState
    data class Listening(val elapsedSeconds: Float, val amplitude: Float) : RadarUiState
    data class Analyzing(val stage: AnalysisStage) : RadarUiState
    data class Success(val result: RecognitionResult) : RadarUiState
    data class Error(val message: String) : RadarUiState
}

enum class AnalysisStage {
    CAPTURING_FILE,
    INSPECTING_URL,
    AI_RECOGNIZING
}

enum class ActiveSheet {
    NONE,
    RESULT,
    SETTINGS,
    ARCHIVE,
    DOWNLOADS
}

class SonicRadarViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val settingsRepo = SettingsRepository(context)
    private val dao = AppDatabase.getInstance(context).radarDao()
    private val aiEngine = SonicAiEngine()
    private val audioEngine = AudioCaptureEngine()
    private val mediaService = MediaIntelligenceService(context)

    val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val archiveList: StateFlow<List<ArchiveEntity>> = dao.observeArchive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadsList: StateFlow<List<DownloadEntity>> = dao.observeDownloads()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val spectrumBars: StateFlow<List<Float>> = audioEngine.spectrumBars
    val micAmplitude: StateFlow<Float> = audioEngine.amplitude
    val isRecording: StateFlow<Boolean> = audioEngine.isRecording

    private val _radarState = MutableStateFlow<RadarUiState>(RadarUiState.Idle)
    val radarState: StateFlow<RadarUiState> = _radarState.asStateFlow()

    private val _activeSheet = MutableStateFlow(ActiveSheet.NONE)
    val activeSheet: StateFlow<ActiveSheet> = _activeSheet.asStateFlow()

    private val _urlInput = MutableStateFlow("")
    val urlInput: StateFlow<String> = _urlInput.asStateFlow()

    private val _loadedLocalUri = MutableStateFlow<Uri?>(null)
    val loadedLocalUri: StateFlow<Uri?> = _loadedLocalUri.asStateFlow()

    private val _loadedLocalName = MutableStateFlow<String?>(null)
    val loadedLocalName: StateFlow<String?> = _loadedLocalName.asStateFlow()

    private val _hardwareDisplay = MutableStateFlow(HardwareDisplayInfo())
    val hardwareDisplay: StateFlow<HardwareDisplayInfo> = _hardwareDisplay.asStateFlow()

    private val _cacheNotice = MutableStateFlow<String?>(null)
    val cacheNotice: StateFlow<String?> = _cacheNotice.asStateFlow()

    private val _downloadToast = MutableStateFlow<String?>(null)
    val downloadToast: StateFlow<String?> = _downloadToast.asStateFlow()

    private val _playingDownloadId = MutableStateFlow<Long?>(null)
    val playingDownloadId: StateFlow<Long?> = _playingDownloadId.asStateFlow()

    private var lastCapturedWav: ByteArray? = null
    private var activeJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null

    fun updateUrlInput(value: String) {
        _urlInput.value = value
    }

    fun clearUrlInput() {
        _urlInput.value = ""
        _loadedLocalUri.value = null
        _loadedLocalName.value = null
    }

    fun openSheet(sheet: ActiveSheet) {
        _activeSheet.value = sheet
    }

    fun dismissSheet() {
        _activeSheet.value = ActiveSheet.NONE
    }

    fun dismissCacheNotice() {
        _cacheNotice.value = null
    }

    fun dismissDownloadToast() {
        _downloadToast.value = null
    }

    fun clearErrorToIdle() {
        if (_radarState.value is RadarUiState.Error) {
            _radarState.value = RadarUiState.Idle
        }
    }

    fun refreshDisplayCapabilities(activity: Activity) {
        DisplayRefreshController.applyRefreshRate(
            activity = activity,
            mode = settings.value.refreshRateMode
        ) { updated ->
            _hardwareDisplay.value = updated
        }
    }

    fun setSpiritTheme(theme: SpiritTheme) {
        viewModelScope.launch { settingsRepo.setSpiritTheme(theme) }
    }

    fun setAppIconStyle(style: AppIconStyle) {
        viewModelScope.launch { settingsRepo.setAppIconStyle(style) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsRepo.setLanguage(language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    }

    fun setRefreshRateMode(activity: Activity, mode: RefreshRateMode) {
        viewModelScope.launch {
            settingsRepo.setRefreshRateMode(mode)
            DisplayRefreshController.applyRefreshRate(activity, mode) { updated ->
                _hardwareDisplay.value = updated
            }
        }
    }

    fun clearAppCache() {
        viewModelScope.launch {
            val freedMb = mediaService.clearAppCache()
            lastCapturedWav = null
            val formatted = String.format(Locale.US, "%.2f MB", freedMb)
            _cacheNotice.value = if (settings.value.language == AppLanguage.ARABIC) {
                "تم تحرير $formatted من الذاكرة المؤقتة"
            } else {
                "Cleared $formatted of cache"
            }
        }
    }

    fun startOrStopMicListen() {
        if (audioEngine.isRecording.value) {
            audioEngine.requestStop()
            return
        }

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            try {
                val observerJob = launch {
                    audioEngine.elapsedSeconds.collect { sec ->
                        if (audioEngine.isRecording.value) {
                            _radarState.value = RadarUiState.Listening(sec, audioEngine.amplitude.value)
                        }
                    }
                }

                val wavBytes = audioEngine.captureWavSample(maxDurationMs = 9_000L)
                observerJob.cancel()
                lastCapturedWav = wavBytes

                _radarState.value = RadarUiState.Analyzing(AnalysisStage.AI_RECOGNIZING)
                val result = aiEngine.analyzeAudioBytes(
                    audioBytes = wavBytes,
                    mimeType = "audio/wav",
                    sourceType = "MIC",
                    sourceLabel = "Live Microphone",
                    uiLanguage = settings.value.language
                )
                saveToArchive(result)
                _radarState.value = RadarUiState.Success(result)
                _activeSheet.value = ActiveSheet.RESULT
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Mic analysis timed out", e)
                _radarState.value = RadarUiState.Error(
                    if (settings.value.language == AppLanguage.ARABIC) {
                        "انتهت مهلة التحليل الصوتي. حاول مرة أخرى."
                    } else {
                        "Audio recognition timed out. Please try again."
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mic recognition failed", e)
                _radarState.value = RadarUiState.Error(
                    e.localizedMessage ?: "Microphone recognition failed."
                )
            }
        }
    }

    fun analyzeLocalMediaUri(uri: Uri) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            try {
                val fileName = mediaService.queryFileName(uri)
                _loadedLocalUri.value = uri
                _loadedLocalName.value = fileName

                _radarState.value = RadarUiState.Analyzing(AnalysisStage.CAPTURING_FILE)
                val (audioBytes, mimeType) = mediaService.extractAudioSnippetForAi(uri)

                _radarState.value = RadarUiState.Analyzing(AnalysisStage.AI_RECOGNIZING)
                val result = aiEngine.analyzeAudioBytes(
                    audioBytes = audioBytes,
                    mimeType = mimeType,
                    sourceType = "FILE",
                    sourceLabel = fileName,
                    localMediaUri = uri.toString(),
                    uiLanguage = settings.value.language
                )
                saveToArchive(result)
                _radarState.value = RadarUiState.Success(result)
                _activeSheet.value = ActiveSheet.RESULT
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "File analysis timed out", e)
                _radarState.value = RadarUiState.Error(
                    if (settings.value.language == AppLanguage.ARABIC) {
                        "انتهت مهلة تحليل الملف. حاول مرة أخرى."
                    } else {
                        "File analysis timed out. Please try again."
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Local file recognition failed", e)
                _radarState.value = RadarUiState.Error(
                    e.localizedMessage ?: "Unable to analyze selected media file."
                )
            }
        }
    }

    fun analyzeAndFetchUrl(rawUrl: String = _urlInput.value) {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            val localUri = _loadedLocalUri.value
            if (localUri != null) {
                extractLocalMediaToDownloads(localUri, _loadedLocalName.value ?: "MT_Sonic_Audio")
                return
            }
            _radarState.value = RadarUiState.Error(
                if (settings.value.language == AppLanguage.ARABIC) {
                    "يرجى لصق رابط فيديو أو صوت أو اختيار ملف محلي أولاً."
                } else {
                    "Please paste a media URL or pick a local file first."
                }
            )
            return
        }

        val normalizedUrl = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        _urlInput.value = normalizedUrl

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            try {
                _radarState.value = RadarUiState.Analyzing(AnalysisStage.INSPECTING_URL)
                val scraped = mediaService.inspectUrlMetadata(normalizedUrl)

                _radarState.value = RadarUiState.Analyzing(AnalysisStage.AI_RECOGNIZING)
                val result = aiEngine.analyzeMediaUrl(
                    url = normalizedUrl,
                    scrapedTitle = scraped.title,
                    scrapedAuthor = scraped.author,
                    scrapedDescription = scraped.description,
                    musicBrainzHint = scraped.musicBrainzHint,
                    platform = scraped.platform,
                    downloadableAudioUrl = scraped.directAudioUrl,
                    uiLanguage = settings.value.language
                )
                saveToArchive(result)
                _radarState.value = RadarUiState.Success(result)
                _activeSheet.value = ActiveSheet.RESULT
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "URL recognition timed out", e)
                _radarState.value = RadarUiState.Error(
                    if (settings.value.language == AppLanguage.ARABIC) {
                        "انتهت مهلة فحص الرابط. حاول مرة أخرى."
                    } else {
                        "URL analysis timed out. Please try again."
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "URL recognition failed", e)
                _radarState.value = RadarUiState.Error(
                    e.localizedMessage ?: "Failed to inspect media URL."
                )
            }
        }
    }

    fun triggerOrbAction() {
        val currentUrl = _urlInput.value.trim()
        if (currentUrl.isNotBlank() && !audioEngine.isRecording.value) {
            analyzeAndFetchUrl(currentUrl)
        } else {
            startOrStopMicListen()
        }
    }

    fun downloadAudioFromResult(result: RecognitionResult) {
        val title = "${result.title}_${result.artist}".take(64)
        when {
            result.localMediaUri.isNotBlank() -> {
                extractLocalMediaToDownloads(Uri.parse(result.localMediaUri), title)
            }
            result.downloadableAudioUrl.isNotBlank() -> {
                downloadRemoteStream(result.downloadableAudioUrl, result.title, result.artist)
            }
            result.sourceType == "MIC" && lastCapturedWav != null -> {
                saveCapturedMicWav(result.title, result.artist)
            }
            else -> {
                _downloadToast.value = if (settings.value.language == AppLanguage.ARABIC) {
                    "لا يوجد بث صوتي مباشر قابل للتنزيل من هذا الرابط المحمي؛ استخدم أزرار YouTube أو ملف محلي لاستخراج الصوت."
                } else {
                    "No direct unprotected audio stream was exposed by this social URL. Use Open on YouTube or pick a local video/audio file to extract."
                }
            }
        }
    }

    private fun extractLocalMediaToDownloads(uri: Uri, desiredTitle: String) {
        viewModelScope.launch {
            val downloadId = dao.insertDownload(
                DownloadEntity(
                    title = desiredTitle,
                    artist = "Local Studio Extraction",
                    fileName = "$desiredTitle.m4a",
                    filePath = "",
                    contentUri = "",
                    mimeType = "audio/mp4",
                    fileSizeBytes = 0L,
                    progress = 5,
                    status = DownloadStatus.DOWNLOADING.name,
                    sourceUrl = uri.toString()
                )
            )
            _activeSheet.value = ActiveSheet.DOWNLOADS
            try {
                val saved = mediaService.extractLocalUriToDownloads(uri, desiredTitle) { pct ->
                    dao.updateDownloadProgress(
                        id = downloadId,
                        progress = pct,
                        status = DownloadStatus.DOWNLOADING.name,
                        size = 0L,
                        filePath = "",
                        contentUri = "",
                        errorMessage = ""
                    )
                }
                dao.updateDownloadProgress(
                    id = downloadId,
                    progress = 100,
                    status = DownloadStatus.COMPLETED.name,
                    size = saved.sizeBytes,
                    filePath = saved.filePath,
                    contentUri = saved.contentUri,
                    errorMessage = ""
                )
            } catch (e: Exception) {
                Log.e(TAG, "Local audio extraction failed", e)
                dao.updateDownloadProgress(
                    id = downloadId,
                    progress = 0,
                    status = DownloadStatus.FAILED.name,
                    size = 0L,
                    filePath = "",
                    contentUri = "",
                    errorMessage = e.localizedMessage ?: "Extraction failed"
                )
            }
        }
    }

    private fun downloadRemoteStream(audioUrl: String, title: String, artist: String) {
        viewModelScope.launch {
            val downloadId = dao.insertDownload(
                DownloadEntity(
                    title = title,
                    artist = artist,
                    fileName = "$title.mp3",
                    filePath = "",
                    contentUri = "",
                    mimeType = "audio/mpeg",
                    fileSizeBytes = 0L,
                    progress = 5,
                    status = DownloadStatus.DOWNLOADING.name,
                    sourceUrl = audioUrl
                )
            )
            _activeSheet.value = ActiveSheet.DOWNLOADS
            try {
                val saved = mediaService.downloadRemoteAudioStream(audioUrl, title) { pct ->
                    dao.updateDownloadProgress(
                        id = downloadId,
                        progress = pct,
                        status = DownloadStatus.DOWNLOADING.name,
                        size = 0L,
                        filePath = "",
                        contentUri = "",
                        errorMessage = ""
                    )
                }
                dao.updateDownloadProgress(
                    id = downloadId,
                    progress = 100,
                    status = DownloadStatus.COMPLETED.name,
                    size = saved.sizeBytes,
                    filePath = saved.filePath,
                    contentUri = saved.contentUri,
                    errorMessage = ""
                )
            } catch (e: Exception) {
                Log.e(TAG, "Stream download failed", e)
                dao.updateDownloadProgress(
                    id = downloadId,
                    progress = 0,
                    status = DownloadStatus.FAILED.name,
                    size = 0L,
                    filePath = "",
                    contentUri = "",
                    errorMessage = e.localizedMessage ?: "Download failed"
                )
            }
        }
    }

    private fun saveCapturedMicWav(title: String, artist: String) {
        val bytes = lastCapturedWav ?: return
        viewModelScope.launch {
            val downloadId = dao.insertDownload(
                DownloadEntity(
                    title = title,
                    artist = artist,
                    fileName = "$title.wav",
                    filePath = "",
                    contentUri = "",
                    mimeType = "audio/wav",
                    fileSizeBytes = bytes.size.toLong(),
                    progress = 50,
                    status = DownloadStatus.DOWNLOADING.name,
                    sourceUrl = "mic://capture"
                )
            )
            _activeSheet.value = ActiveSheet.DOWNLOADS
            try {
                val saved = mediaService.saveWavBytesToDownloads(bytes, title)
                dao.updateDownloadProgress(
                    id = downloadId,
                    progress = 100,
                    status = DownloadStatus.COMPLETED.name,
                    size = saved.sizeBytes,
                    filePath = saved.filePath,
                    contentUri = saved.contentUri,
                    errorMessage = ""
                )
            } catch (e: Exception) {
                dao.updateDownloadProgress(
                    id = downloadId,
                    progress = 0,
                    status = DownloadStatus.FAILED.name,
                    size = 0L,
                    filePath = "",
                    contentUri = "",
                    errorMessage = e.localizedMessage ?: "Save failed"
                )
            }
        }
    }

    fun togglePlayDownload(entity: DownloadEntity) {
        if (_playingDownloadId.value == entity.id) {
            stopPlayback()
            return
        }
        stopPlayback()
        val file = File(entity.filePath)
        if (!file.exists()) {
            _downloadToast.value = "Audio file not found on disk."
            return
        }
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    _playingDownloadId.value = null
                }
                prepare()
                start()
            }
            _playingDownloadId.value = entity.id
        } catch (e: Exception) {
            Log.e(TAG, "Playback error", e)
            _playingDownloadId.value = null
        }
    }

    private fun stopPlayback() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _playingDownloadId.value = null
    }

    fun deleteArchiveItem(id: Long) {
        viewModelScope.launch { dao.deleteArchiveById(id) }
    }

    fun openArchivedResult(entity: ArchiveEntity) {
        val res = RecognitionResult(
            title = entity.title,
            artist = entity.artist,
            albumOrContext = entity.albumOrContext,
            platform = entity.platform,
            confidence = entity.confidence,
            detectedLanguage = entity.detectedLanguage,
            lyricsTranscription = entity.lyricsTranscription,
            isRemixOrEdited = entity.isRemixOrEdited,
            editStyleNote = entity.editStyleNote,
            youtubeUrl = entity.youtubeUrl,
            spotifyUrl = entity.spotifyUrl,
            googleSearchUrl = entity.googleSearchUrl,
            sourceUrl = entity.sourceUrl,
            downloadableAudioUrl = entity.downloadableAudioUrl,
            localMediaUri = entity.localMediaUri,
            sourceType = entity.sourceType,
            timestamp = entity.timestamp
        )
        _radarState.value = RadarUiState.Success(res)
        _activeSheet.value = ActiveSheet.RESULT
    }

    fun deleteDownloadItem(entity: DownloadEntity) {
        if (_playingDownloadId.value == entity.id) stopPlayback()
        viewModelScope.launch {
            runCatching { File(entity.filePath).delete() }
            dao.deleteDownloadById(entity.id)
        }
    }

    fun handleIncomingShareIntent(intent: Intent?) {
        if (intent == null || intent.action != Intent.ACTION_SEND) return
        val type = intent.type.orEmpty()
        if (type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            val urlMatch = Regex("""https?://\S+""").find(sharedText)?.value ?: sharedText.trim()
            if (urlMatch.isNotBlank()) {
                _urlInput.value = urlMatch
                analyzeAndFetchUrl(urlMatch)
            }
        } else if (type.startsWith("audio/") || type.startsWith("video/")) {
            val streamUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            if (streamUri != null) {
                analyzeLocalMediaUri(streamUri)
            }
        }
    }

    private suspend fun saveToArchive(result: RecognitionResult) {
        dao.insertArchive(
            ArchiveEntity(
                title = result.title,
                artist = result.artist,
                albumOrContext = result.albumOrContext,
                platform = result.platform,
                confidence = result.confidence,
                detectedLanguage = result.detectedLanguage,
                lyricsTranscription = result.lyricsTranscription,
                isRemixOrEdited = result.isRemixOrEdited,
                editStyleNote = result.editStyleNote,
                youtubeUrl = result.youtubeUrl,
                spotifyUrl = result.spotifyUrl,
                googleSearchUrl = result.googleSearchUrl,
                sourceUrl = result.sourceUrl,
                downloadableAudioUrl = result.downloadableAudioUrl,
                localMediaUri = result.localMediaUri,
                sourceType = result.sourceType,
                timestamp = result.timestamp
            )
        )
    }

    override fun onCleared() {
        super.onCleared()
        stopPlayback()
    }
}
