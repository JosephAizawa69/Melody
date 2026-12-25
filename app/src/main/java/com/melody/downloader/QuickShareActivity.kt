package com.melody.downloader

import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import coil.compose.AsyncImage
import com.melody.downloader.data.SettingsStore
import com.melody.downloader.engine.DownloadService
import com.melody.downloader.engine.MelodyDownloadEngine
import com.melody.downloader.model.AppSettings
import com.melody.downloader.model.DownloadFormat
import com.melody.downloader.model.Mp3Quality
import com.melody.downloader.model.Mp4Quality
import com.melody.downloader.model.SizeEstimator
import com.melody.downloader.model.UrlUtils
import com.melody.downloader.model.VideoPreview
import com.melody.downloader.ui.components.RippleLogoBadge
import com.melody.downloader.ui.theme.LocalMelodyColors
import com.melody.downloader.ui.theme.MelodyIcons
import com.melody.downloader.ui.theme.MelodyTheme
import com.melody.downloader.util.DisplayUtils
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Compact translucent Liquid Glass Quick-Share pop-up that floats cleanly
 * directly over YouTube when sharing a link to Melody.
 */
class QuickShareActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Enable native frosted window blur behind the pop-up on Android 12+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply {
                blurBehindRadius = 32
            }
        }

        val sharedText = if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)
        } else {
            null
        }
        val url = UrlUtils.extractYouTubeUrl(sharedText)
        if (url == null) {
            Toast.makeText(this, "No valid YouTube URL found.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val settingsStore = SettingsStore(applicationContext)

        setContent {
            var settings by remember { mutableStateOf(AppSettings()) }
            var visible by remember { mutableStateOf(false) }
            var selectedFormat by remember { mutableStateOf(DownloadFormat.MP3) }
            var selectedMp3Quality by remember { mutableStateOf(Mp3Quality.BEST) }
            var selectedMp4Quality by remember { mutableStateOf(Mp4Quality.FHD_1080) }
            var preview by remember { mutableStateOf<VideoPreview?>(null) }
            var isLoading by remember { mutableStateOf(true) }
            var errorText by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(Unit) {
                val loaded = settingsStore.current()
                settings = loaded
                selectedFormat = loaded.defaultFormat
                selectedMp3Quality = loaded.defaultMp3Quality
                selectedMp4Quality = loaded.defaultMp4Quality
                DisplayUtils.applyPreferredRefreshRate(this@QuickShareActivity, loaded.refreshRateMode)
                visible = true

                try {
                    val info = MelodyDownloadEngine.fetchPreview(applicationContext, url)
                    preview = info
                    // Step down automatically if requested MP4 resolution isn't available.
                    if (selectedMp4Quality !in info.availableVideoQualities) {
                        selectedMp4Quality = info.highestAvailableMp4()
                    }
                } catch (exc: Exception) {
                    errorText = MelodyDownloadEngine.friendlyError(exc)
                } finally {
                    isLoading = false
                }
            }

            MelodyTheme(
                themeMode = settings.themeMode,
                accentPreset = settings.accentPreset
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { finish() }
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    AnimatedVisibility(
                        visible = visible,
                        enter = slideInVertically(
                            initialOffsetY = { it / 2 },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
                    ) {
                        LiquidGlassSheet(
                            settings = settings,
                            preview = preview,
                            isLoading = isLoading,
                            errorText = errorText,
                            selectedFormat = selectedFormat,
                            selectedMp3Quality = selectedMp3Quality,
                            selectedMp4Quality = selectedMp4Quality,
                            onFormatSelect = { selectedFormat = it },
                            onMp3Select = { selectedMp3Quality = it },
                            onMp4Select = { selectedMp4Quality = it },
                            onOpenFullApp = {
                                val appIntent = Intent(this@QuickShareActivity, MainActivity::class.java).apply {
                                    action = Intent.ACTION_SEND
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, url)
                                }
                                startActivity(appIntent)
                                finish()
                            },
                            onDownload = {
                                if (settings.wifiOnlyDownloads && !isOnWifi()) {
                                    Toast.makeText(
                                        this@QuickShareActivity,
                                        "Wi-Fi Only mode is enabled in Melody Settings.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                startBackgroundDownload(
                                    url = url,
                                    format = selectedFormat,
                                    mp3Quality = selectedMp3Quality,
                                    mp4Quality = selectedMp4Quality,
                                    preview = preview
                                )
                                finish()
                            }
                        )
                    }
                }
            }
        }
    }

    private fun startBackgroundDownload(
        url: String,
        format: DownloadFormat,
        mp3Quality: Mp3Quality,
        mp4Quality: Mp4Quality,
        preview: VideoPreview?
    ) {
        val jobId = UUID.randomUUID().toString()
        val intent = Intent(this, DownloadService::class.java).apply {
            action = DownloadService.ACTION_START_DOWNLOAD
            putExtra(DownloadService.EXTRA_JOB_ID, jobId)
            putExtra(DownloadService.EXTRA_URL, url)
            putExtra(DownloadService.EXTRA_FORMAT, format.name)
            putExtra(DownloadService.EXTRA_MP3_QUALITY, mp3Quality.name)
            putExtra(DownloadService.EXTRA_MP4_QUALITY, mp4Quality.name)
            putExtra(DownloadService.EXTRA_TITLE, preview?.title ?: "YouTube Media")
            putExtra(DownloadService.EXTRA_UPLOADER, preview?.uploader ?: "")
            putExtra(DownloadService.EXTRA_THUMBNAIL, preview?.thumbnailUrl ?: "")
            putExtra(DownloadService.EXTRA_DURATION, preview?.durationSeconds ?: 0L)
        }
        ContextCompat.startForegroundService(applicationContext, intent)
        val qualityLabel = if (format == DownloadFormat.MP3) mp3Quality.label else mp4Quality.label
        Toast.makeText(
            applicationContext,
            "Melody downloading ${format.extension.uppercase()} · $qualityLabel",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun isOnWifi(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}

@Composable
private fun LiquidGlassSheet(
    settings: AppSettings,
    preview: VideoPreview?,
    isLoading: Boolean,
    errorText: String?,
    selectedFormat: DownloadFormat,
    selectedMp3Quality: Mp3Quality,
    selectedMp4Quality: Mp4Quality,
    onFormatSelect: (DownloadFormat) -> Unit,
    onMp3Select: (Mp3Quality) -> Unit,
    onMp4Select: (Mp4Quality) -> Unit,
    onOpenFullApp: () -> Unit,
    onDownload: () -> Unit
) {
    val colors = LocalMelodyColors.current
    val sheetShape = RoundedCornerShape(28.dp)

    val glassFill = if (colors.isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0xD612223C),
                Color(0xCC0B1528)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xE6FFFFFF),
                Color(0xD9EBF5FF)
            )
        )
    }

    val specularBorder = if (colors.isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.28f),
                colors.vibrant.copy(alpha = 0.22f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.95f),
                colors.primary.copy(alpha = 0.22f)
            )
        )
    }

    val availableMp4 = preview?.availableVideoQualities ?: Mp4Quality.entries
    val estimatedSize = remember(preview, selectedFormat, selectedMp3Quality, selectedMp4Quality, settings) {
        if (!settings.showEstimatedSize || preview == null || preview.durationSeconds <= 0L) {
            0L
        } else if (selectedFormat == DownloadFormat.MP3) {
            SizeEstimator.estimateMp3Bytes(preview.durationSeconds, selectedMp3Quality, settings.embedThumbnailAndMetadata)
        } else {
            SizeEstimator.estimateMp4Bytes(preview, selectedMp4Quality)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 440.dp)
            .shadow(
                elevation = 24.dp,
                shape = sheetShape,
                ambientColor = colors.primary.copy(alpha = 0.30f),
                spotColor = colors.primary.copy(alpha = 0.28f)
            )
            .clip(sheetShape)
            .background(glassFill)
            .border(width = 1.25.dp, brush = specularBorder, shape = sheetShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {} // Consume taps inside glass sheet
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .animateContentSize(
                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Subtle glass grab handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.inkMuted.copy(alpha = 0.30f))
            )

            // Compact Brand Header + Open App Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RippleLogoBadge(sizeDp = 34)
                    Column {
                        Text(
                            text = "Quick Download",
                            color = colors.inkPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Melody · MP3/MP4",
                            color = colors.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                IconButton(
                    onClick = onOpenFullApp,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.10f))
                ) {
                    Icon(
                        imageVector = MelodyIcons.OpenInNew,
                        contentDescription = "Open full Melody app",
                        tint = colors.primary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Compact Video Metadata Strip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (colors.isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, if (colors.isDark) Color.White.copy(alpha = 0.1f) else Color.White)
            ) {
                when {
                    isLoading -> Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = colors.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Fetching video info…",
                            color = colors.inkSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    preview != null -> Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.primary.copy(alpha = 0.14f))
                        ) {
                            if (preview.thumbnailUrl.isNotBlank()) {
                                AsyncImage(
                                    model = preview.thumbnailUrl,
                                    contentDescription = preview.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                            if (preview.durationSeconds > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(3.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color.Black.copy(alpha = 0.78f))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = UrlUtils.formatDuration(preview.durationSeconds),
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preview.title,
                                color = colors.inkPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 16.sp
                            )
                            Text(
                                text = preview.uploader,
                                color = colors.inkMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    else -> Text(
                        text = errorText ?: "Ready to download directly from YouTube.",
                        color = colors.inkSecondary,
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Frosted Pill Format Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (colors.isDark) Color.White.copy(alpha = 0.08f) else colors.primary.copy(alpha = 0.09f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    DownloadFormat.MP3 to MelodyIcons.MusicNote,
                    DownloadFormat.MP4 to MelodyIcons.VideoLibrary
                ).forEach { (fmt, icon) ->
                    val selected = fmt == selectedFormat
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .then(
                                if (selected) {
                                    Modifier.background(
                                        Brush.horizontalGradient(listOf(colors.primary, colors.vibrant))
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { onFormatSelect(fmt) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) Color.White else colors.inkPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (fmt == DownloadFormat.MP3) "MP3 Audio" else "MP4 Video",
                                color = if (selected) Color.White else colors.inkPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Quality Selector Row (unavailable MP4 resolutions dimmed)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (selectedFormat == DownloadFormat.MP3) {
                    Mp3Quality.entries.forEach { q ->
                        GlassQualityChip(
                            label = q.label,
                            selected = selectedMp3Quality == q,
                            enabled = true,
                            onClick = { onMp3Select(q) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Mp4Quality.entries.forEach { q ->
                        val ok = q in availableMp4
                        GlassQualityChip(
                            label = if (ok) q.label else "N/A",
                            selected = selectedMp4Quality == q && ok,
                            enabled = ok,
                            onClick = { onMp4Select(q) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Read-only estimated file size readout
            if (estimatedSize > 0L) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 2.dp)
                ) {
                    Icon(
                        imageVector = MelodyIcons.Storage,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Estimated size: ~${UrlUtils.formatBytes(estimatedSize)}",
                        color = colors.inkSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Single Sleek Download Action Button
            val qualityTag = if (selectedFormat == DownloadFormat.MP3) selectedMp3Quality.label else selectedMp4Quality.label
            Button(
                onClick = onDownload,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = MelodyIcons.Download,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Download ${selectedFormat.extension.uppercase()} · $qualityTag",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun GlassQualityChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMelodyColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = when {
            !enabled -> Color.Transparent
            selected -> colors.primary.copy(alpha = 0.16f)
            colors.isDark -> Color.White.copy(alpha = 0.06f)
            else -> Color.White.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = when {
                !enabled -> colors.cardBorder.copy(alpha = 0.4f)
                selected -> colors.primary
                colors.isDark -> Color.White.copy(alpha = 0.12f)
                else -> Color.White
            }
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 7.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = when {
                    !enabled -> colors.inkMuted.copy(alpha = 0.5f)
                    selected -> colors.primary
                    else -> colors.inkPrimary
                },
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
