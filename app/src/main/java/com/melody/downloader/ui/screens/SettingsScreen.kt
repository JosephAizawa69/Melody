package com.melody.downloader.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.melody.downloader.BuildConfig
import com.melody.downloader.model.AccentPreset
import com.melody.downloader.model.AppSettings
import com.melody.downloader.model.DownloadFormat
import com.melody.downloader.model.EngineChannel
import com.melody.downloader.model.Mp3Quality
import com.melody.downloader.model.Mp4Quality
import com.melody.downloader.model.RefreshRateMode
import com.melody.downloader.model.SaveFolderMode
import com.melody.downloader.model.ThemeMode
import com.melody.downloader.ui.theme.LocalMelodyColors
import com.melody.downloader.ui.theme.MelodyIcons
import com.melody.downloader.ui.theme.horizontalCutoutPadding
import com.melody.downloader.util.LinkLauncher

// Crisp vector icons for Telegram & GitHub
private val TelegramVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "Telegram",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(21.94f, 4.62f)
            curveTo(22.14f, 3.75f, 21.3f, 3.05f, 20.47f, 3.38f)
            lineTo(2.74f, 10.35f)
            curveTo(1.88f, 10.69f, 1.91f, 11.92f, 2.79f, 12.21f)
            lineTo(7.35f, 13.71f)
            lineTo(17.92f, 7.05f)
            curveTo(18.42f, 6.75f, 18.88f, 6.91f, 18.5f, 7.25f)
            lineTo(9.94f, 14.98f)
            lineTo(9.62f, 19.72f)
            curveTo(10.08f, 19.72f, 10.29f, 19.51f, 10.55f, 19.26f)
            lineTo(12.78f, 17.09f)
            lineTo(17.42f, 20.51f)
            curveTo(18.28f, 20.98f, 18.89f, 20.74f, 19.11f, 19.72f)
            lineTo(21.94f, 4.62f)
            close()
        }
    }.build()
}

private val GitHubVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "GitHub",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White), pathFillType = PathFillType.EvenOdd) {
            moveTo(12f, 2f)
            curveTo(6.477f, 2f, 2f, 6.484f, 2f, 12.017f)
            curveTo(2f, 16.442f, 4.865f, 20.197f, 8.839f, 21.522f)
            curveTo(9.339f, 21.612f, 9.521f, 21.305f, 9.521f, 21.041f)
            curveTo(9.521f, 20.804f, 9.513f, 20.175f, 9.508f, 19.342f)
            curveTo(6.726f, 19.947f, 6.139f, 17.999f, 6.139f, 17.999f)
            curveTo(5.684f, 16.842f, 5.029f, 16.535f, 5.029f, 16.535f)
            curveTo(4.121f, 15.915f, 5.098f, 15.928f, 5.098f, 15.928f)
            curveTo(6.101f, 15.999f, 6.629f, 16.96f, 6.629f, 16.96f)
            curveTo(7.521f, 18.49f, 8.97f, 18.048f, 9.541f, 17.792f)
            curveTo(9.631f, 17.145f, 9.889f, 16.704f, 10.175f, 16.454f)
            curveTo(7.954f, 16.202f, 5.62f, 15.342f, 5.62f, 11.505f)
            curveTo(5.62f, 10.412f, 6.01f, 9.519f, 6.649f, 8.818f)
            curveTo(6.546f, 8.565f, 6.203f, 7.548f, 6.747f, 6.169f)
            curveTo(6.747f, 6.169f, 7.586f, 5.9f, 9.497f, 7.196f)
            curveTo(10.295f, 6.974f, 11.15f, 6.863f, 12f, 6.859f)
            curveTo(12.85f, 6.863f, 13.705f, 6.974f, 14.505f, 7.196f)
            curveTo(16.414f, 5.9f, 17.251f, 6.169f, 17.251f, 6.169f)
            curveTo(17.797f, 7.548f, 17.454f, 8.565f, 17.351f, 8.818f)
            curveTo(17.991f, 9.519f, 18.38f, 10.412f, 18.38f, 11.505f)
            curveTo(18.38f, 15.352f, 16.042f, 16.199f, 13.813f, 16.446f)
            curveTo(14.172f, 16.756f, 14.491f, 17.367f, 14.491f, 18.303f)
            curveTo(14.491f, 19.644f, 14.479f, 20.725f, 14.479f, 21.041f)
            curveTo(14.479f, 21.307f, 14.658f, 21.617f, 15.166f, 21.52f)
            curveTo(19.138f, 20.193f, 22f, 16.44f, 22f, 12.017f)
            curveTo(22f, 6.484f, 17.523f, 2f, 12f, 2f)
            close()
        }
    }.build()
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    activeRefreshHz: Int,
    maxRefreshHz: Int,
    engineVersion: String,
    ffmpegReady: Boolean,
    isUpdatingEngine: Boolean,
    engineStatusMessage: String?,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onPickCustomFolder: () -> Unit,
    onUpdateEngineClick: () -> Unit,
    onClearHistory: () -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMelodyColors.current
    val context = LocalContext.current
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Pinned Lively Blue Header (status bar never overlaps content)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(listOf(colors.vibrant, colors.primary))
                )
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .horizontalCutoutPadding()
        ) {
            Column {
                Text(
                    text = "Settings",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp
                )
                Text(
                    text = "Customize theme, refresh rate, quality & yt-dlp",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .horizontalCutoutPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. APPEARANCE
                item(key = "appearance") {
                    SettingsSectionCard(title = "Appearance") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Theme Mode",
                                color = colors.inkPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    OptionPill(
                                        label = mode.label,
                                        selected = settings.themeMode == mode,
                                        onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        SettingsDivider()

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Blue Accent Shade",
                                color = colors.inkPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AccentPreset.entries.forEach { preset ->
                                    val selected = settings.accentPreset == preset
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                onUpdateSettings { it.copy(accentPreset = preset) }
                                            }
                                            .padding(vertical = 6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(
                                                            Color(preset.secondaryHex),
                                                            Color(preset.primaryHex)
                                                        )
                                                    )
                                                )
                                                .then(
                                                    if (selected) {
                                                        Modifier.border(
                                                            2.5.dp,
                                                            colors.inkPrimary,
                                                            CircleShape
                                                        )
                                                    } else {
                                                        Modifier
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Selected",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = preset.label.substringBefore(" "),
                                            color = if (selected) colors.primary else colors.inkMuted,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        SettingsDivider()

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Refresh Rate",
                                color = colors.inkPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RefreshRateMode.entries.forEach { mode ->
                                    OptionPill(
                                        label = mode.label,
                                        selected = settings.refreshRateMode == mode,
                                        onClick = {
                                            onUpdateSettings { it.copy(refreshRateMode = mode) }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            val refreshSubtitle = when (settings.refreshRateMode) {
                                RefreshRateMode.MAX ->
                                    "Requesting up to ${if (maxRefreshHz >= 118) 120 else maxRefreshHz} Hz (screen max: $maxRefreshHz Hz · active: $activeRefreshHz Hz)."
                                RefreshRateMode.SYSTEM ->
                                    "Following your phone's default rate (active: $activeRefreshHz Hz — many phones run apps at 60 Hz)."
                                RefreshRateMode.SIXTY ->
                                    "Capping to 60 Hz to help save battery (active: $activeRefreshHz Hz)."
                            }
                            Text(
                                text = refreshSubtitle,
                                color = colors.inkMuted,
                                fontSize = 11.5.sp
                            )
                        }

                        SettingsDivider()

                        ToggleRow(
                            title = "Animated Soundwave Header",
                            subtitle = "Gently animate the curved blue wave on Home",
                            checked = settings.animatedWaveHeader,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(animatedWaveHeader = enabled) }
                            }
                        )
                    }
                }

                // 2. DOWNLOADS & QUALITY
                item(key = "downloads") {
                    SettingsSectionCard(title = "Downloads & Quality") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Default Format",
                                color = colors.inkPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DownloadFormat.entries.forEach { fmt ->
                                    OptionPill(
                                        label = fmt.label,
                                        selected = settings.defaultFormat == fmt,
                                        onClick = { onUpdateSettings { it.copy(defaultFormat = fmt) } },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        SettingsDivider()

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Default MP3 Quality",
                                color = colors.inkPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Mp3Quality.entries.forEach { q ->
                                    OptionPill(
                                        label = q.label,
                                        selected = settings.defaultMp3Quality == q,
                                        onClick = {
                                            onUpdateSettings { it.copy(defaultMp3Quality = q) }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        SettingsDivider()

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Default MP4 Quality",
                                color = colors.inkPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Mp4Quality.entries.forEach { q ->
                                    OptionPill(
                                        label = q.label,
                                        selected = settings.defaultMp4Quality == q,
                                        onClick = {
                                            onUpdateSettings { it.copy(defaultMp4Quality = q) }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        SettingsDivider()

                        ToggleRow(
                            title = "Show Estimated File Size",
                            subtitle = "Display approximate download size when picking MP3/MP4 quality",
                            checked = settings.showEstimatedSize,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(showEstimatedSize = enabled) }
                            }
                        )

                        SettingsDivider()

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Save Folder",
                                color = colors.inkPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            SaveFolderMode.entries.forEach { mode ->
                                val selected = settings.saveFolderMode == mode
                                val subtitle = if (mode == SaveFolderMode.CUSTOM && settings.customFolderLabel.isNotBlank()) {
                                    "Selected: ${settings.customFolderLabel}"
                                } else {
                                    mode.description
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) colors.softTint else colors.background,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) colors.primary else colors.cardBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (mode == SaveFolderMode.CUSTOM) {
                                                onPickCustomFolder()
                                            } else {
                                                onUpdateSettings { it.copy(saveFolderMode = mode) }
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = MelodyIcons.Folder,
                                            contentDescription = null,
                                            tint = if (selected) colors.primary else colors.inkMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = mode.label,
                                                color = colors.inkPrimary,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = subtitle,
                                                color = colors.inkMuted,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Active",
                                                tint = colors.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SettingsDivider()

                        ToggleRow(
                            title = "Embed Thumbnail & Metadata",
                            subtitle = "Add album cover, title & artist tags to MP3 files",
                            checked = settings.embedThumbnailAndMetadata,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(embedThumbnailAndMetadata = enabled) }
                            }
                        )

                        SettingsDivider()

                        ToggleRow(
                            title = "Wi-Fi Only Downloads",
                            subtitle = "Warn before using mobile data for downloads",
                            checked = settings.wifiOnlyDownloads,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(wifiOnlyDownloads = enabled) }
                            }
                        )

                        SettingsDivider()

                        ToggleRow(
                            title = "Auto-Paste YouTube Link",
                            subtitle = "Detect & fill copied YouTube URLs on app launch",
                            checked = settings.autoPasteClipboard,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(autoPasteClipboard = enabled) }
                            }
                        )
                    }
                }

                // 3. ENGINE (yt-dlp)
                item(key = "engine") {
                    SettingsSectionCard(title = "Engine (yt-dlp)") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isUpdatingEngine, onClick = onUpdateEngineClick)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Update yt-dlp Engine",
                                    color = colors.inkPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = engineStatusMessage
                                        ?: "Installed: $engineVersion · Tap to check for updates",
                                    color = colors.inkMuted,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.softTint
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isUpdatingEngine) {
                                        CircularProgressIndicator(
                                            color = colors.primary,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Update",
                                                color = colors.primary,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SettingsDivider()

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Update Channel",
                                color = colors.inkPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EngineChannel.entries.forEach { channel ->
                                    OptionPill(
                                        label = channel.label,
                                        selected = settings.engineChannel == channel,
                                        onClick = {
                                            onUpdateSettings { it.copy(engineChannel = channel) }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Text(
                                text = settings.engineChannel.description,
                                color = colors.inkMuted,
                                fontSize = 11.5.sp
                            )
                        }

                        SettingsDivider()

                        ToggleRow(
                            title = "Auto-Check Updates on Wi-Fi",
                            subtitle = "Keep yt-dlp fresh silently when opening Melody",
                            checked = settings.autoCheckEngineUpdates,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(autoCheckEngineUpdates = enabled) }
                            }
                        )
                    }
                }

                // 4. NOTIFICATIONS & STORAGE
                item(key = "storage") {
                    SettingsSectionCard(title = "Notifications & Storage") {
                        ToggleRow(
                            title = "Download Notifications",
                            subtitle = "Show live progress & saved alerts in notification bar",
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(notificationsEnabled = enabled) }
                            }
                        )

                        SettingsDivider()

                        ActionRow(
                            icon = MelodyIcons.DeleteSweep,
                            title = "Clear Recent History",
                            subtitle = "Removes in-app list only (saved files stay safe)",
                            onClick = { showClearHistoryDialog = true }
                        )

                        SettingsDivider()

                        ActionRow(
                            icon = MelodyIcons.CleaningServices,
                            title = "Clear Temp Cache",
                            subtitle = "Delete leftover temporary conversion files",
                            onClick = onClearCache
                        )
                    }
                }

                // ABOUT
                item(key = "about") {
                    SettingsSectionCard(title = "About") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.softTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Melody, MP3/MP4 Downloader",
                                    color = colors.inkPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Version ${BuildConfig.VERSION_NAME} · Architecture: arm64-v8a",
                                    color = colors.inkMuted,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "yt-dlp: $engineVersion · FFmpeg: ${if (ffmpegReady) "Ready" else "Unavailable"}",
                                    color = colors.inkMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // VERY BOTTOM: Developer Credit (Joseph Aizawa) + Telegram & GitHub Icons
                item(key = "credit") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "CREATED BY",
                                    color = colors.primary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.1.sp
                                )
                                Text(
                                    text = "Joseph Aizawa",
                                    color = colors.inkPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.3).sp
                                )
                                Text(
                                    text = "Reach out on Telegram or view projects on GitHub",
                                    color = colors.inkMuted,
                                    fontSize = 12.sp
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Direct Telegram Icon Button
                                SocialIconButton(
                                    icon = TelegramVector,
                                    label = "Telegram",
                                    backgroundBrush = Brush.linearGradient(
                                        listOf(Color(0xFF2AABEE), Color(0xFF1D8ED6))
                                    ),
                                    onClick = { LinkLauncher.openTelegram(context) }
                                )

                                // Direct GitHub Icon Button
                                SocialIconButton(
                                    icon = GitHubVector,
                                    label = "GitHub",
                                    backgroundBrush = Brush.linearGradient(
                                        listOf(Color(0xFF24292F), Color(0xFF0D1117))
                                    ),
                                    onClick = { LinkLauncher.openGitHub(context) }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Clear Recent History?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This clears Melody's in-app downloads list. Your saved MP3 and MP4 files will remain on your device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearHistoryDialog = false
                        onClearHistory()
                    }
                ) {
                    Text("Clear", color = colors.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SocialIconButton(
    icon: ImageVector,
    label: String,
    backgroundBrush: Brush,
    onClick: () -> Unit
) {
    val colors = LocalMelodyColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(backgroundBrush),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = label,
            color = colors.inkSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = LocalMelodyColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            color = colors.primary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsDivider() {
    val colors = LocalMelodyColors.current
    HorizontalDivider(
        color = colors.cardBorder.copy(alpha = 0.7f),
        thickness = 0.8.dp
    )
}

@Composable
private fun OptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMelodyColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) colors.primary else colors.softTint
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 9.dp, horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) Color.White else colors.inkSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalMelodyColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = colors.inkPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = colors.inkMuted,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = colors.cardBorder
            )
        )
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalMelodyColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.softTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.inkPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = colors.inkMuted,
                fontSize = 12.sp
            )
        }
    }
}
