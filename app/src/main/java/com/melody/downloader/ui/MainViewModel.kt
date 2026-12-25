package com.melody.downloader.ui

import android.app.Application
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.melody.downloader.data.SettingsStore
import com.melody.downloader.engine.DownloadRepository
import com.melody.downloader.engine.DownloadService
import com.melody.downloader.engine.MelodyDownloadEngine
import com.melody.downloader.model.AppSettings
import com.melody.downloader.model.DownloadFormat
import com.melody.downloader.model.DownloadItem
import com.melody.downloader.model.Mp3Quality
import com.melody.downloader.model.Mp4Quality
import com.melody.downloader.model.SaveFolderMode
import com.melody.downloader.model.UrlUtils
import com.melody.downloader.model.VideoPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appCtx = application.applicationContext
    private val settingsStore = SettingsStore(appCtx)

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val downloads: StateFlow<List<DownloadItem>> = DownloadRepository.items

    private val _urlText = MutableStateFlow("")
    val urlText: StateFlow<String> = _urlText.asStateFlow()

    private val _selectedFormat = MutableStateFlow(DownloadFormat.MP3)
    val selectedFormat: StateFlow<DownloadFormat> = _selectedFormat.asStateFlow()

    // Defaults to highest available quality (320 kbps MP3 / 1080p MP4)
    private val _selectedMp3Quality = MutableStateFlow(Mp3Quality.BEST)
    val selectedMp3Quality: StateFlow<Mp3Quality> = _selectedMp3Quality.asStateFlow()

    private val _selectedMp4Quality = MutableStateFlow(Mp4Quality.FHD_1080)
    val selectedMp4Quality: StateFlow<Mp4Quality> = _selectedMp4Quality.asStateFlow()

    private val _preview = MutableStateFlow<VideoPreview?>(null)
    val preview: StateFlow<VideoPreview?> = _preview.asStateFlow()

    private val _isLoadingPreview = MutableStateFlow(false)
    val isLoadingPreview: StateFlow<Boolean> = _isLoadingPreview.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _engineVersion = MutableStateFlow("Checking…")
    val engineVersion: StateFlow<String> = _engineVersion.asStateFlow()

    private val _ffmpegReady = MutableStateFlow(true)
    val ffmpegReady: StateFlow<Boolean> = _ffmpegReady.asStateFlow()

    private val _isUpdatingEngine = MutableStateFlow(false)
    val isUpdatingEngine: StateFlow<Boolean> = _isUpdatingEngine.asStateFlow()

    private val _engineStatusMessage = MutableStateFlow<String?>(null)
    val engineStatusMessage: StateFlow<String?> = _engineStatusMessage.asStateFlow()

    private val _wifiWarningPending = MutableStateFlow(false)
    val wifiWarningPending: StateFlow<Boolean> = _wifiWarningPending.asStateFlow()

    private var previewJob: Job? = null
    private var autoPasteChecked = false
    private var defaultsLoaded = false

    init {
        viewModelScope.launch {
            val loaded = settingsStore.current()
            if (!defaultsLoaded) {
                defaultsLoaded = true
                _selectedFormat.value = loaded.defaultFormat
                _selectedMp3Quality.value = loaded.defaultMp3Quality
                _selectedMp4Quality.value = loaded.defaultMp4Quality
            }
            refreshEngineStatus()
            if (loaded.autoCheckEngineUpdates && isOnWifi()) {
                checkAndUpdateEngine(silent = true)
            }
        }
    }

    fun onAppResumed() {
        if (!autoPasteChecked) {
            autoPasteChecked = true
            viewModelScope.launch {
                val cfg = settingsStore.current()
                if (cfg.autoPasteClipboard && _urlText.value.isBlank()) {
                    tryPasteFromClipboard(silent = true)
                }
            }
        }
    }

    fun refreshEngineStatus() {
        viewModelScope.launch {
            val version = MelodyDownloadEngine.getEngineVersion(appCtx)
            _engineVersion.value = version
            _ffmpegReady.value = MelodyDownloadEngine.ffmpegReady
        }
    }

    fun handleIncomingSharedText(sharedText: String?) {
        val extracted = UrlUtils.extractYouTubeUrl(sharedText) ?: return
        _urlText.value = extracted
        _errorMessage.value = null
        fetchPreview(extracted)
    }

    fun onUrlChange(value: String) {
        _urlText.value = value
        _errorMessage.value = null
        val trimmed = value.trim()
        if (trimmed.isBlank()) {
            previewJob?.cancel()
            _preview.value = null
            _isLoadingPreview.value = false
            return
        }
        if (UrlUtils.isValidYouTubeUrl(trimmed) && _preview.value?.url != trimmed) {
            previewJob?.cancel()
            previewJob = viewModelScope.launch {
                delay(480)
                fetchPreview(trimmed)
            }
        }
    }

    fun clearUrl() {
        previewJob?.cancel()
        _urlText.value = ""
        _preview.value = null
        _isLoadingPreview.value = false
        _errorMessage.value = null
        // Reset back to preferred highest quality default for next video
        _selectedMp3Quality.value = settings.value.defaultMp3Quality
        _selectedMp4Quality.value = settings.value.defaultMp4Quality
    }

    fun pasteFromClipboard() {
        tryPasteFromClipboard(silent = false)
    }

    private fun tryPasteFromClipboard(silent: Boolean) {
        val clipboard = appCtx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val hasText = clipboard?.primaryClipDescription?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true ||
            clipboard?.primaryClipDescription?.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML) == true
        val rawText = if (hasText) {
            clipboard?.primaryClip?.getItemAt(0)?.coerceToText(appCtx)?.toString()
        } else {
            null
        }
        val ytUrl = UrlUtils.extractYouTubeUrl(rawText)
        if (ytUrl != null) {
            _urlText.value = ytUrl
            _errorMessage.value = null
            fetchPreview(ytUrl)
        } else if (!rawText.isNullOrBlank() && !silent) {
            _urlText.value = rawText.trim()
            _errorMessage.value = "Please paste a valid YouTube link (youtube.com or youtu.be)."
        } else if (!silent) {
            Toast.makeText(appCtx, "No YouTube URL found in clipboard.", Toast.LENGTH_SHORT).show()
        }
    }

    fun fetchPreview(targetUrl: String = _urlText.value.trim()) {
        val clean = UrlUtils.extractYouTubeUrl(targetUrl)
        if (clean == null) {
            _errorMessage.value = "Please enter a valid YouTube URL (youtube.com or youtu.be)."
            return
        }
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            _isLoadingPreview.value = true
            _errorMessage.value = null
            try {
                val info = MelodyDownloadEngine.fetchPreview(appCtx, clean)
                _preview.value = info
                // Automatically select highest available MP4 quality (stepping down if unavailable)
                val preferredMp4 = settings.value.defaultMp4Quality
                _selectedMp4Quality.value = if (preferredMp4 in info.availableVideoQualities) {
                    preferredMp4
                } else {
                    info.highestAvailableMp4()
                }
            } catch (exc: Exception) {
                _preview.value = null
                _errorMessage.value = MelodyDownloadEngine.friendlyError(exc)
            } finally {
                _isLoadingPreview.value = false
            }
        }
    }

    fun selectFormat(format: DownloadFormat) {
        _selectedFormat.value = format
    }

    fun selectMp3Quality(quality: Mp3Quality) {
        _selectedMp3Quality.value = quality
    }

    fun selectMp4Quality(quality: Mp4Quality) {
        _selectedMp4Quality.value = quality
    }

    fun requestDownload() {
        val cleanUrl = UrlUtils.extractYouTubeUrl(_urlText.value)
        if (cleanUrl == null) {
            _errorMessage.value = "Paste a valid YouTube link first."
            return
        }
        _errorMessage.value = null
        if (settings.value.wifiOnlyDownloads && !isOnWifi()) {
            _wifiWarningPending.value = true
            return
        }
        dispatchDownload(cleanUrl)
    }

    fun confirmMobileDataDownload() {
        _wifiWarningPending.value = false
        val cleanUrl = UrlUtils.extractYouTubeUrl(_urlText.value) ?: return
        dispatchDownload(cleanUrl)
    }

    fun dismissWifiWarning() {
        _wifiWarningPending.value = false
    }

    private fun dispatchDownload(url: String) {
        val jobId = UUID.randomUUID().toString()
        val p = _preview.value?.takeIf { it.url == url }
        val intent = Intent(appCtx, DownloadService::class.java).apply {
            action = DownloadService.ACTION_START_DOWNLOAD
            putExtra(DownloadService.EXTRA_JOB_ID, jobId)
            putExtra(DownloadService.EXTRA_URL, url)
            putExtra(DownloadService.EXTRA_FORMAT, _selectedFormat.value.name)
            putExtra(DownloadService.EXTRA_MP3_QUALITY, _selectedMp3Quality.value.name)
            putExtra(DownloadService.EXTRA_MP4_QUALITY, _selectedMp4Quality.value.name)
            putExtra(DownloadService.EXTRA_TITLE, p?.title ?: "YouTube Media")
            putExtra(DownloadService.EXTRA_UPLOADER, p?.uploader ?: "")
            putExtra(DownloadService.EXTRA_THUMBNAIL, p?.thumbnailUrl ?: "")
            putExtra(DownloadService.EXTRA_DURATION, p?.durationSeconds ?: 0L)
        }
        ContextCompat.startForegroundService(appCtx, intent)
        Toast.makeText(
            appCtx,
            "Downloading ${_selectedFormat.value.extension.uppercase()}…",
            Toast.LENGTH_SHORT
        ).show()
    }

    fun cancelDownload(item: DownloadItem) {
        val intent = Intent(appCtx, DownloadService::class.java).apply {
            action = DownloadService.ACTION_CANCEL
            putExtra(DownloadService.EXTRA_JOB_ID, item.id)
        }
        appCtx.startService(intent)
    }

    fun removeItem(item: DownloadItem) {
        DownloadRepository.remove(item.id)
    }

    fun clearHistory() {
        DownloadRepository.clearHistory()
        Toast.makeText(appCtx, "Recent history cleared.", Toast.LENGTH_SHORT).show()
    }

    fun clearTempCache() {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) {
                MelodyDownloadEngine.clearTempCache(appCtx)
            }
            val msg = if (freed > 0L) "Cleared ${UrlUtils.formatBytes(freed)} of temp files." else "Cache is already clean."
            Toast.makeText(appCtx, msg, Toast.LENGTH_SHORT).show()
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsStore.update(transform)
        }
    }

    fun setCustomFolder(treeUri: Uri) {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            appCtx.contentResolver.takePersistableUriPermission(treeUri, flags)
        }
        val doc = DocumentFile.fromTreeUri(appCtx, treeUri)
        val label = doc?.name ?: "Custom Folder"
        updateSettings {
            it.copy(
                saveFolderMode = SaveFolderMode.CUSTOM,
                customFolderUri = treeUri.toString(),
                customFolderLabel = label
            )
        }
        Toast.makeText(appCtx, "Save folder set to $label", Toast.LENGTH_SHORT).show()
    }

    fun checkAndUpdateEngine(silent: Boolean = false) {
        if (_isUpdatingEngine.value) return
        viewModelScope.launch {
            _isUpdatingEngine.value = true
            if (!silent) {
                _engineStatusMessage.value = "Checking ${settings.value.engineChannel.label} channel…"
            }
            val result = MelodyDownloadEngine.updateEngine(appCtx, settings.value.engineChannel)
            _engineVersion.value = result.version
            _engineStatusMessage.value = result.message
            _isUpdatingEngine.value = false
            if (!silent || result.updated) {
                Toast.makeText(appCtx, result.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun isOnWifi(): Boolean {
        val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}
