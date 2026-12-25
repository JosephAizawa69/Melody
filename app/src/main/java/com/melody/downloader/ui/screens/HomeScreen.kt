package com.melody.downloader.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.melody.downloader.model.AppSettings
import com.melody.downloader.model.DownloadFormat
import com.melody.downloader.model.DownloadItem
import com.melody.downloader.model.Mp3Quality
import com.melody.downloader.model.Mp4Quality
import com.melody.downloader.model.SizeEstimator
import com.melody.downloader.model.UrlUtils
import com.melody.downloader.model.VideoPreview
import com.melody.downloader.ui.components.DownloadRow
import com.melody.downloader.ui.components.VideoPreviewCard
import com.melody.downloader.ui.components.WaveHeader
import com.melody.downloader.ui.theme.LocalMelodyColors
import com.melody.downloader.ui.theme.MelodyIcons
import com.melody.downloader.ui.theme.horizontalCutoutPadding

@Composable
fun HomeScreen(
    urlText: String,
    selectedFormat: DownloadFormat,
    selectedMp3Quality: Mp3Quality,
    selectedMp4Quality: Mp4Quality,
    preview: VideoPreview?,
    isLoadingPreview: Boolean,
    errorMessage: String?,
    recentDownloads: List<DownloadItem>,
    settings: AppSettings,
    onUrlChange: (String) -> Unit,
    onPasteClick: () -> Unit,
    onClearClick: () -> Unit,
    onFetchPreview: () -> Unit,
    onFormatSelect: (DownloadFormat) -> Unit,
    onMp3QualitySelect: (Mp3Quality) -> Unit,
    onMp4QualitySelect: (Mp4Quality) -> Unit,
    onDownloadClick: () -> Unit,
    onViewAllClick: () -> Unit,
    onOpenItem: (DownloadItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMelodyColors.current
    val cutout = WindowInsets.displayCutout.asPaddingValues()

    val estimatedSizeBytes = remember(
        preview,
        selectedFormat,
        selectedMp3Quality,
        selectedMp4Quality,
        settings.embedThumbnailAndMetadata,
        settings.showEstimatedSize
    ) {
        if (!settings.showEstimatedSize || preview == null || preview.durationSeconds <= 0L) {
            0L
        } else if (selectedFormat == DownloadFormat.MP3) {
            SizeEstimator.estimateMp3Bytes(
                durationSeconds = preview.durationSeconds,
                quality = selectedMp3Quality,
                embedArt = settings.embedThumbnailAndMetadata
            )
        } else {
            SizeEstimator.estimateMp4Bytes(preview, selectedMp4Quality)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        val isWideLandscape = maxWidth >= 600.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Curved Blue Header with overlapping URL pill
            item(key = "header") {
                WaveHeader(
                    urlText = urlText,
                    onUrlChange = onUrlChange,
                    onPasteClick = onPasteClick,
                    onClearClick = onClearClick,
                    onSubmitUrl = onFetchPreview,
                    animatedWave = settings.animatedWaveHeader,
                    compactLandscape = isWideLandscape
                )
                Spacer(modifier = Modifier.height(if (isWideLandscape) 34.dp else 38.dp))
            }

            if (!errorMessage.isNullOrBlank()) {
                item(key = "error") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp)
                            .horizontalCutoutPadding(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFFF1F2),
                        border = BorderStroke(1.dp, Color(0xFFFECDD3))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = MelodyIcons.ErrorOutline,
                                contentDescription = null,
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = errorMessage,
                                color = Color(0xFFB91C1C),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            if (isWideLandscape) {
                // Balanced Two-Column Landscape Layout
                item(key = "landscape_body") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .horizontalCutoutPadding(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (isLoadingPreview || preview != null) {
                                VideoPreviewCard(preview = preview, isLoading = isLoadingPreview)
                            }
                            FormatAndDownloadSection(
                                selectedFormat = selectedFormat,
                                selectedMp3Quality = selectedMp3Quality,
                                selectedMp4Quality = selectedMp4Quality,
                                availableVideoQualities = preview?.availableVideoQualities ?: Mp4Quality.entries,
                                estimatedSizeBytes = estimatedSizeBytes,
                                onFormatSelect = onFormatSelect,
                                onMp3QualitySelect = onMp3QualitySelect,
                                onMp4QualitySelect = onMp4QualitySelect,
                                onDownloadClick = onDownloadClick
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            RecentHeader(
                                hasItems = recentDownloads.isNotEmpty(),
                                onViewAllClick = onViewAllClick
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (recentDownloads.isEmpty()) {
                                EmptyRecentCard()
                            } else {
                                Column {
                                    val previewItems = recentDownloads.take(4)
                                    previewItems.forEach { item ->
                                        DownloadRow(
                                            item = item,
                                            onOpen = { onOpenItem(item) }
                                        )
                                        if (item.id != previewItems.last().id) {
                                            HorizontalDivider(
                                                color = colors.cardBorder.copy(alpha = 0.7f),
                                                thickness = 0.8.dp,
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Classic Portrait Layout (Option B)
                if (isLoadingPreview || preview != null) {
                    item(key = "preview") {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 18.dp)
                                .horizontalCutoutPadding()
                                .animateContentSize(
                                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                                )
                        ) {
                            VideoPreviewCard(preview = preview, isLoading = isLoadingPreview)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                item(key = "controls") {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 18.dp)
                            .horizontalCutoutPadding()
                    ) {
                        FormatAndDownloadSection(
                            selectedFormat = selectedFormat,
                            selectedMp3Quality = selectedMp3Quality,
                            selectedMp4Quality = selectedMp4Quality,
                            availableVideoQualities = preview?.availableVideoQualities ?: Mp4Quality.entries,
                            estimatedSizeBytes = estimatedSizeBytes,
                            onFormatSelect = onFormatSelect,
                            onMp3QualitySelect = onMp3QualitySelect,
                            onMp4QualitySelect = onMp4QualitySelect,
                            onDownloadClick = onDownloadClick
                        )
                    }
                }

                item(key = "recent_header") {
                    Spacer(modifier = Modifier.height(24.dp))
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 18.dp)
                            .horizontalCutoutPadding()
                    ) {
                        RecentHeader(
                            hasItems = recentDownloads.isNotEmpty(),
                            onViewAllClick = onViewAllClick
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (recentDownloads.isEmpty()) {
                    item(key = "recent_empty") {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 18.dp)
                                .horizontalCutoutPadding()
                        ) {
                            EmptyRecentCard()
                        }
                    }
                } else {
                    val previewItems = recentDownloads.take(4)
                    items(previewItems, key = { it.id }) { item ->
                        Column(
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .horizontalCutoutPadding()
                        ) {
                            DownloadRow(
                                item = item,
                                onOpen = { onOpenItem(item) }
                            )
                            if (item.id != previewItems.last().id) {
                                HorizontalDivider(
                                    color = colors.cardBorder.copy(alpha = 0.7f),
                                    thickness = 0.8.dp,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pinned Status Bar Backdrop — prevents scrolled content from colliding with clock/battery icons!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(
                    Brush.horizontalGradient(listOf(colors.vibrant, colors.primary))
                )
                .align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun FormatAndDownloadSection(
    selectedFormat: DownloadFormat,
    selectedMp3Quality: Mp3Quality,
    selectedMp4Quality: Mp4Quality,
    availableVideoQualities: List<Mp4Quality>,
    estimatedSizeBytes: Long,
    onFormatSelect: (DownloadFormat) -> Unit,
    onMp3QualitySelect: (Mp3Quality) -> Unit,
    onMp4QualitySelect: (Mp4Quality) -> Unit,
    onDownloadClick: () -> Unit
) {
    val colors = LocalMelodyColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
            )
    ) {
        Text(
            text = "Select Format",
            color = colors.inkPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.3).sp
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FormatCard(
                title = "MP3 Audio",
                subtitle = "${selectedMp3Quality.label} · ${selectedMp3Quality.hint}",
                icon = MelodyIcons.MusicNote,
                selected = selectedFormat == DownloadFormat.MP3,
                onClick = { onFormatSelect(DownloadFormat.MP3) },
                modifier = Modifier.weight(1f)
            )
            FormatCard(
                title = "MP4 Video",
                subtitle = "${selectedMp4Quality.label} · ${selectedMp4Quality.hint}",
                icon = MelodyIcons.VideoLibrary,
                selected = selectedFormat == DownloadFormat.MP4,
                onClick = { onFormatSelect(DownloadFormat.MP4) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Quality selector chips (unavailable MP4 resolutions dimmed cleanly)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectedFormat == DownloadFormat.MP3) {
                Mp3Quality.entries.forEach { q ->
                    QualityChip(
                        label = q.label,
                        selected = selectedMp3Quality == q,
                        enabled = true,
                        onClick = { onMp3QualitySelect(q) },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Mp4Quality.entries.forEach { q ->
                    val available = q in availableVideoQualities
                    QualityChip(
                        label = if (available) q.label else "${q.label} N/A",
                        selected = selectedMp4Quality == q && available,
                        enabled = available,
                        onClick = { onMp4QualitySelect(q) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Read-only estimated file size readout (updates automatically when switching quality)
        if (estimatedSizeBytes > 0L) {
            Spacer(modifier = Modifier.height(9.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(start = 2.dp)
            ) {
                Icon(
                    imageVector = MelodyIcons.Storage,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Estimated file size: ~${UrlUtils.formatBytes(estimatedSizeBytes)}",
                    color = colors.inkSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onDownloadClick,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = Color.White
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 6.dp,
                pressedElevation = 2.dp
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(18.dp),
                    ambientColor = colors.primary.copy(alpha = 0.3f),
                    spotColor = colors.primary.copy(alpha = 0.36f)
                )
        ) {
            Icon(
                imageVector = MelodyIcons.Download,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Download Now",
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp
            )
        }
    }
}

@Composable
private fun RecentHeader(
    hasItems: Boolean,
    onViewAllClick: () -> Unit
) {
    val colors = LocalMelodyColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Recent Downloads",
            color = colors.inkPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.3).sp
        )
        if (hasItems) {
            Text(
                text = "View All",
                color = colors.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onViewAllClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun EmptyRecentCard() {
    val colors = LocalMelodyColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(colors.softTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MelodyIcons.Download,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(23.dp)
                )
            }
            Text(
                text = "No downloads yet",
                color = colors.inkPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Paste a YouTube link above or share a video straight to Melody.",
                color = colors.inkMuted,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun FormatCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMelodyColors.current
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .height(80.dp)
            .clip(shape)
            .then(
                if (selected) {
                    Modifier.background(
                        Brush.linearGradient(listOf(colors.primary, colors.vibrant))
                    )
                } else {
                    Modifier.background(colors.softTint)
                }
            )
            .clickable(onClick = onClick)
    ) {
        Surface(
            color = Color.Transparent,
            shape = shape,
            border = if (selected) null else BorderStroke(1.2.dp, colors.cardBorder),
            modifier = Modifier.fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else colors.inkPrimary,
                    modifier = Modifier.size(25.dp)
                )
                Spacer(modifier = Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = if (selected) Color.White else colors.inkPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = if (selected) Color.White.copy(alpha = 0.88f) else colors.inkMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QualityChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMelodyColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = when {
            !enabled -> colors.softTint.copy(alpha = 0.45f)
            selected -> colors.softTint
            else -> colors.surface
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = when {
                !enabled -> colors.cardBorder.copy(alpha = 0.5f)
                selected -> colors.primary
                else -> colors.cardBorder
            }
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = when {
                    !enabled -> colors.inkMuted.copy(alpha = 0.55f)
                    selected -> colors.primary
                    else -> colors.inkSecondary
                },
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
