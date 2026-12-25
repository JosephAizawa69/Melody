package com.melody.downloader.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.melody.downloader.model.DownloadFormat
import com.melody.downloader.model.DownloadItem
import com.melody.downloader.ui.components.DownloadRow
import com.melody.downloader.ui.theme.LocalMelodyColors
import com.melody.downloader.ui.theme.MelodyIcons
import com.melody.downloader.ui.theme.horizontalCutoutPadding

private enum class LibraryFilter(val label: String) {
    ALL("All"),
    MP3("MP3 Audio"),
    MP4("MP4 Video")
}

@Composable
fun DownloadsScreen(
    items: List<DownloadItem>,
    onOpenItem: (DownloadItem) -> Unit,
    onShareItem: (DownloadItem) -> Unit,
    onCancelItem: (DownloadItem) -> Unit,
    onDeleteItem: (DownloadItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMelodyColors.current
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    var filter by remember { mutableStateOf(LibraryFilter.ALL) }

    val filtered = remember(items, filter) {
        when (filter) {
            LibraryFilter.ALL -> items
            LibraryFilter.MP3 -> items.filter { it.format == DownloadFormat.MP3 }
            LibraryFilter.MP4 -> items.filter { it.format == DownloadFormat.MP4 }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Matching Lively Blue Compact Header (pinned above list so status bar never overlaps!)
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
                    text = "Downloads",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp
                )
                Text(
                    text = "${items.size} ${if (items.size == 1) "item" else "items"} in your Melody library",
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 780.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LibraryFilter.entries.forEach { tab ->
                        val selected = tab == filter
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) colors.primary else colors.surface,
                            border = BorderStroke(1.dp, if (selected) colors.primary else colors.cardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { filter = tab }
                        ) {
                            Text(
                                text = tab.label,
                                color = if (selected) Color.White else colors.inkSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(colors.softTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = MelodyIcons.FolderOpen,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                text = "Nothing here yet",
                                color = colors.inkPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Saved MP3 and MP4 files will appear right here for quick playback and sharing.",
                                color = colors.inkMuted,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            Column {
                                DownloadRow(
                                    item = item,
                                    onOpen = { onOpenItem(item) },
                                    onShare = { onShareItem(item) },
                                    onCancel = { onCancelItem(item) },
                                    onDelete = { onDeleteItem(item) },
                                    showExpandedActions = true
                                )
                                HorizontalDivider(
                                    color = colors.cardBorder.copy(alpha = 0.65f),
                                    thickness = 0.8.dp,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                            }
                        }
                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}
