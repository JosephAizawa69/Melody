package com.melody.downloader.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.melody.downloader.model.DownloadFormat
import com.melody.downloader.model.DownloadItem
import com.melody.downloader.model.DownloadStatus
import com.melody.downloader.model.UrlUtils
import com.melody.downloader.ui.theme.LocalMelodyColors
import com.melody.downloader.ui.theme.MelodyIcons

@Composable
fun DownloadRow(
    item: DownloadItem,
    onOpen: () -> Unit,
    onShare: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    showExpandedActions: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalMelodyColors.current
    val isActive = item.status == DownloadStatus.QUEUED ||
        item.status == DownloadStatus.FETCHING ||
        item.status == DownloadStatus.DOWNLOADING ||
        item.status == DownloadStatus.PROCESSING

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = item.status == DownloadStatus.COMPLETED, onClick = onOpen),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Square thumbnail or format fallback
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(colors.softTint),
                contentAlignment = Alignment.Center
            ) {
                if (item.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (item.format == DownloadFormat.MP3) {
                            MelodyIcons.MusicNote
                        } else {
                            MelodyIcons.VideoLibrary
                        },
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    color = colors.inkPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Vibrant format badge matching Option B
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (item.format == DownloadFormat.MP3) colors.primary
                                else colors.vibrant
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = item.format.extension.uppercase(),
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.3.sp
                        )
                    }

                    val subtitleText = when (item.status) {
                        DownloadStatus.COMPLETED -> {
                            val size = UrlUtils.formatBytes(item.fileSizeBytes)
                            val kind = if (item.format == DownloadFormat.MP3) "Audio" else "Video"
                            listOf(size, kind).filter { it.isNotBlank() }.joinToString(" · ")
                        }
                        DownloadStatus.FAILED -> item.errorMessage.ifBlank { "Download failed" }
                        DownloadStatus.CANCELLED -> "Cancelled"
                        else -> {
                            val eta = UrlUtils.formatEta(item.etaSeconds)
                            if (eta.isNotBlank()) "${item.stageText} · $eta" else item.stageText
                        }
                    }

                    Text(
                        text = subtitleText,
                        color = if (item.status == DownloadStatus.FAILED) Color(0xFFDC2626) else colors.inkMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right Status / Circular Progress Ring (matching Option B!)
            when {
                isActive -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressRing(
                            progress = (item.progress / 100f).coerceIn(0f, 1f),
                            label = "${item.progress.toInt()}%",
                            activeColor = colors.primary,
                            trackColor = colors.primary.copy(alpha = 0.16f),
                            textColor = colors.inkPrimary
                        )
                        if (onCancel != null && showExpandedActions) {
                            IconButton(
                                onClick = onCancel,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cancel",
                                    tint = colors.inkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                item.status == DownloadStatus.COMPLETED -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showExpandedActions && onShare != null) {
                            IconButton(onClick = onShare, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share file",
                                    tint = colors.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        if (showExpandedActions && onDelete != null) {
                            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    imageVector = MelodyIcons.DeleteOutline,
                                    contentDescription = "Remove from list",
                                    tint = colors.inkMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (!showExpandedActions) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Completed",
                                tint = colors.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                item.status == DownloadStatus.FAILED -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = MelodyIcons.ErrorOutline,
                            contentDescription = "Failed",
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(24.dp)
                        )
                        if (showExpandedActions && onDelete != null) {
                            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    imageVector = MelodyIcons.DeleteOutline,
                                    contentDescription = "Remove",
                                    tint = colors.inkMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                else -> {
                    if (showExpandedActions && onDelete != null) {
                        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = MelodyIcons.DeleteOutline,
                                contentDescription = "Remove",
                                tint = colors.inkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(colors.softTint)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CircularProgressRing(
    progress: Float,
    label: String,
    activeColor: Color,
    trackColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(44.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 3.5.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0.03f, 1f),
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = label,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
