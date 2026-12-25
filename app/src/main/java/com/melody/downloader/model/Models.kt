package com.melody.downloader.model

import androidx.compose.runtime.Immutable

enum class DownloadFormat(val extension: String, val label: String) {
    MP3("mp3", "MP3 Audio"),
    MP4("mp4", "MP4 Video")
}

enum class Mp3Quality(val bitrate: String, val bitrateKbps: Int, val label: String, val hint: String) {
    BEST("320", 320, "320 kbps", "Best"),
    BALANCED("192", 192, "192 kbps", "Balanced"),
    COMPACT("128", 128, "128 kbps", "Compact")
}

enum class Mp4Quality(val maxHeight: Int, val label: String, val hint: String) {
    FHD_1080(1080, "1080p", "Full HD"),
    HD_720(720, "720p", "HD"),
    SD_480(480, "480p", "SD"),
    LOW_360(360, "360p", "Compact")
}

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("Follow System")
}

enum class RefreshRateMode(val label: String, val targetHz: Float) {
    MAX("Max / 120 Hz", 120f),
    SYSTEM("System", 0f),
    SIXTY("60 Hz", 60f)
}

enum class AccentPreset(
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val deepHex: Long,
    val softTintHex: Long
) {
    ELECTRIC_BLUE("Electric Blue", 0xFF0D6EFF, 0xFF00A6FF, 0xFF0048C7, 0xFFEAF3FF),
    SKY_CYAN("Sky Cyan", 0xFF0088FF, 0xFF00C2FF, 0xFF005FC2, 0xFFE5F6FF),
    OCEAN_COBALT("Ocean Cobalt", 0xFF1D4ED8, 0xFF3898FF, 0xFF15379D, 0xFFEAF0FF),
    ROYAL_SAPPHIRE("Royal Sapphire", 0xFF0A5CE8, 0xFF2FA8FF, 0xFF063FA8, 0xFFE9F2FF)
}

enum class SaveFolderMode(val label: String, val description: String) {
    DOWNLOADS("Downloads/Melody", "All MP3 & MP4 files in Downloads/Melody"),
    SPLIT("Music & Movies", "MP3 in Music/Melody, MP4 in Movies/Melody"),
    CUSTOM("Custom Folder", "Save to a folder you choose")
}

enum class EngineChannel(val label: String, val description: String) {
    STABLE("Stable", "Recommended monthly releases"),
    NIGHTLY("Nightly", "Fastest fixes when YouTube changes")
}

enum class DownloadStatus {
    QUEUED,
    FETCHING,
    DOWNLOADING,
    PROCESSING,
    COMPLETED,
    FAILED,
    CANCELLED
}

@Immutable
data class VideoPreview(
    val url: String,
    val title: String,
    val uploader: String,
    val durationSeconds: Long,
    val viewCount: Long,
    val thumbnailUrl: String,
    val isLive: Boolean = false,
    val availableVideoQualities: List<Mp4Quality> = Mp4Quality.entries,
    val estimatedMp4SizesBytes: Map<Mp4Quality, Long> = emptyMap()
) {
    /** Highest available MP4 quality for this video, stepping down cleanly. */
    fun highestAvailableMp4(): Mp4Quality {
        return Mp4Quality.entries.firstOrNull { it in availableVideoQualities } ?: Mp4Quality.LOW_360
    }
}

@Immutable
data class DownloadItem(
    val id: String,
    val url: String,
    val title: String,
    val uploader: String = "",
    val thumbnailUrl: String = "",
    val durationSeconds: Long = 0L,
    val format: DownloadFormat,
    val qualityLabel: String,
    val status: DownloadStatus,
    val stageText: String = "Preparing…",
    val progress: Float = 0f,
    val etaSeconds: Long = -1L,
    val fileSizeBytes: Long = 0L,
    val savedUri: String = "",
    val savedDisplayPath: String = "",
    val errorMessage: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
data class AppSettings(
    // Appearance
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val accentPreset: AccentPreset = AccentPreset.ELECTRIC_BLUE,
    val animatedWaveHeader: Boolean = true,
    val refreshRateMode: RefreshRateMode = RefreshRateMode.MAX,

    // Downloads & Quality (defaults to highest available!)
    val defaultFormat: DownloadFormat = DownloadFormat.MP3,
    val defaultMp3Quality: Mp3Quality = Mp3Quality.BEST,
    val defaultMp4Quality: Mp4Quality = Mp4Quality.FHD_1080,
    val showEstimatedSize: Boolean = true,
    val saveFolderMode: SaveFolderMode = SaveFolderMode.DOWNLOADS,
    val customFolderUri: String = "",
    val customFolderLabel: String = "",
    val embedThumbnailAndMetadata: Boolean = true,
    val wifiOnlyDownloads: Boolean = false,
    val autoPasteClipboard: Boolean = false,

    // Engine (yt-dlp)
    val engineChannel: EngineChannel = EngineChannel.STABLE,
    val autoCheckEngineUpdates: Boolean = false,

    // Notifications
    val notificationsEnabled: Boolean = true
)

object SizeEstimator {
    /**
     * Estimate MP3 file size from duration & bitrate.
     * Adds ~850 KB cover-art/ID3 allowance when metadata embedding is enabled
     * (calibrated closely against real 4:13 downloads: 10.9 MB / 7.0 MB / 5.1 MB).
     */
    fun estimateMp3Bytes(
        durationSeconds: Long,
        quality: Mp3Quality,
        embedArt: Boolean
    ): Long {
        if (durationSeconds <= 0L) return 0L
        val audioBytes = (durationSeconds * quality.bitrateKbps * 1000L) / 8L
        val overheadBytes = if (embedArt) 880_000L else 120_000L
        return audioBytes + overheadBytes
    }

    /**
     * Estimate MP4 size using yt-dlp's reported stream size when available,
     * falling back to realistic H.264/AAC average bitrate per resolution.
     */
    fun estimateMp4Bytes(
        preview: VideoPreview,
        quality: Mp4Quality
    ): Long {
        val reported = preview.estimatedMp4SizesBytes[quality]
        if (reported != null && reported > 0L) return reported
        if (preview.durationSeconds <= 0L) return 0L
        val approxTotalKbps = when (quality) {
            Mp4Quality.FHD_1080 -> 2400L
            Mp4Quality.HD_720 -> 1300L
            Mp4Quality.SD_480 -> 700L
            Mp4Quality.LOW_360 -> 420L
        }
        return (preview.durationSeconds * approxTotalKbps * 1000L) / 8L
    }
}
