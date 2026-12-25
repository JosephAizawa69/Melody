package com.melody.downloader

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.melody.downloader.model.DownloadFormat
import com.melody.downloader.model.DownloadItem
import com.melody.downloader.ui.MainViewModel
import com.melody.downloader.ui.screens.DownloadsScreen
import com.melody.downloader.ui.screens.HomeScreen
import com.melody.downloader.ui.screens.SettingsScreen
import com.melody.downloader.ui.theme.LocalMelodyColors
import com.melody.downloader.ui.theme.MelodyIcons
import com.melody.downloader.ui.theme.MelodyTheme
import com.melody.downloader.ui.theme.horizontalCutoutPadding
import com.melody.downloader.util.DisplayUtils

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    DOWNLOADS("Downloads", MelodyIcons.Download),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE)
        )

        handleShareIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()
            val urlText by viewModel.urlText.collectAsState()
            val selectedFormat by viewModel.selectedFormat.collectAsState()
            val selectedMp3Quality by viewModel.selectedMp3Quality.collectAsState()
            val selectedMp4Quality by viewModel.selectedMp4Quality.collectAsState()
            val preview by viewModel.preview.collectAsState()
            val isLoadingPreview by viewModel.isLoadingPreview.collectAsState()
            val errorMessage by viewModel.errorMessage.collectAsState()
            val downloads by viewModel.downloads.collectAsState()
            val engineVersion by viewModel.engineVersion.collectAsState()
            val ffmpegReady by viewModel.ffmpegReady.collectAsState()
            val isUpdatingEngine by viewModel.isUpdatingEngine.collectAsState()
            val engineStatusMessage by viewModel.engineStatusMessage.collectAsState()
            val wifiWarningPending by viewModel.wifiWarningPending.collectAsState()

            var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
            var activeRefreshHz by rememberSaveable { mutableStateOf(60) }
            var maxRefreshHz by rememberSaveable { mutableStateOf(120) }

            // Request 120 Hz / 60 Hz / System live when setting changes and refresh displayed Hz readout
            LaunchedEffect(settings.refreshRateMode) {
                DisplayUtils.applyPreferredRefreshRate(this@MainActivity, settings.refreshRateMode)
                kotlinx.coroutines.delay(220)
                val info = DisplayUtils.getDisplayInfo(this@MainActivity)
                activeRefreshHz = info.activeHz
                maxRefreshHz = info.maxSupportedHz
            }

            val notifPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { }

            val storagePermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { }

            val folderPickerLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocumentTree()
            ) { uri: Uri? ->
                if (uri != null) {
                    viewModel.setCustomFolder(uri)
                }
            }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                } else if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    }
                }
            }

            MelodyTheme(
                themeMode = settings.themeMode,
                accentPreset = settings.accentPreset
            ) {
                val colors = LocalMelodyColors.current

                // Match bottom 3-button / gesture nav bar seamlessly to Melody's surface color
                SideEffect {
                    val navArgb = colors.surface.toArgb()
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                        navigationBarStyle = if (colors.isDark) {
                            SystemBarStyle.dark(navArgb)
                        } else {
                            SystemBarStyle.light(navArgb, navArgb)
                        }
                    )
                }

                Scaffold(
                    containerColor = colors.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        MelodyBottomNav(
                            currentTab = currentTab,
                            onSelect = { currentTab = it }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        Crossfade(
                            targetState = currentTab,
                            animationSpec = tween(durationMillis = 160),
                            label = "tab_crossfade"
                        ) { tab ->
                            when (tab) {
                                AppTab.HOME -> HomeScreen(
                                    urlText = urlText,
                                    selectedFormat = selectedFormat,
                                    selectedMp3Quality = selectedMp3Quality,
                                    selectedMp4Quality = selectedMp4Quality,
                                    preview = preview,
                                    isLoadingPreview = isLoadingPreview,
                                    errorMessage = errorMessage,
                                    recentDownloads = downloads,
                                    settings = settings,
                                    onUrlChange = viewModel::onUrlChange,
                                    onPasteClick = viewModel::pasteFromClipboard,
                                    onClearClick = viewModel::clearUrl,
                                    onFetchPreview = { viewModel.fetchPreview() },
                                    onFormatSelect = viewModel::selectFormat,
                                    onMp3QualitySelect = viewModel::selectMp3Quality,
                                    onMp4QualitySelect = viewModel::selectMp4Quality,
                                    onDownloadClick = viewModel::requestDownload,
                                    onViewAllClick = { currentTab = AppTab.DOWNLOADS },
                                    onOpenItem = ::openDownloadedItem
                                )

                                AppTab.DOWNLOADS -> DownloadsScreen(
                                    items = downloads,
                                    onOpenItem = ::openDownloadedItem,
                                    onShareItem = ::shareDownloadedItem,
                                    onCancelItem = viewModel::cancelDownload,
                                    onDeleteItem = viewModel::removeItem
                                )

                                AppTab.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    activeRefreshHz = activeRefreshHz,
                                    maxRefreshHz = maxRefreshHz,
                                    engineVersion = engineVersion,
                                    ffmpegReady = ffmpegReady,
                                    isUpdatingEngine = isUpdatingEngine,
                                    engineStatusMessage = engineStatusMessage,
                                    onUpdateSettings = viewModel::updateSettings,
                                    onPickCustomFolder = { folderPickerLauncher.launch(null) },
                                    onUpdateEngineClick = { viewModel.checkAndUpdateEngine(silent = false) },
                                    onClearHistory = viewModel::clearHistory,
                                    onClearCache = viewModel::clearTempCache
                                )
                            }
                        }
                    }
                }

                if (wifiWarningPending) {
                    AlertDialog(
                        onDismissRequest = viewModel::dismissWifiWarning,
                        title = { Text("Mobile Data Warning", fontWeight = FontWeight.Bold) },
                        text = {
                            Text("Wi-Fi Only Downloads is turned on in Settings. Do you want to download this file using mobile data?")
                        },
                        confirmButton = {
                            TextButton(onClick = viewModel::confirmMobileDataDownload) {
                                Text("Download Anyway", color = colors.primary, fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = viewModel::dismissWifiWarning) {
                                Text("Cancel")
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
        DisplayUtils.applyPreferredRefreshRate(this, viewModel.settings.value.refreshRateMode)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            DisplayUtils.applyPreferredRefreshRate(this, viewModel.settings.value.refreshRateMode)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            viewModel.handleIncomingSharedText(shared)
        }
    }

    private fun openDownloadedItem(item: DownloadItem) {
        if (item.savedUri.isBlank()) {
            Toast.makeText(this, "File path is unavailable.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val uri = Uri.parse(item.savedUri)
            val mime = if (item.format == DownloadFormat.MP3) "audio/*" else "video/*"
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(viewIntent, "Open with"))
        } catch (_: Exception) {
            Toast.makeText(this, "No app found to open this file.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareDownloadedItem(item: DownloadItem) {
        if (item.savedUri.isBlank()) return
        try {
            val uri = Uri.parse(item.savedUri)
            val mime = if (item.format == DownloadFormat.MP3) "audio/mpeg" else "video/mp4"
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, "Share ${item.title}"))
        } catch (_: Exception) {
            Toast.makeText(this, "Could not share this file.", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun MelodyBottomNav(
    currentTab: AppTab,
    onSelect: (AppTab) -> Unit
) {
    val colors = LocalMelodyColors.current
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    Surface(
        color = colors.surface,
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .horizontalCutoutPadding()
                .padding(vertical = 8.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val selected = tab == currentTab
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(tab) }
                        .padding(horizontal = 22.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) colors.primary else colors.inkMuted,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = tab.label,
                        color = if (selected) colors.primary else colors.inkMuted,
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
