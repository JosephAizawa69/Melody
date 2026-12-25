package com.melody.downloader.engine

import android.content.Context
import com.melody.downloader.model.AppSettings
import com.melody.downloader.model.DownloadFormat
import com.melody.downloader.model.EngineChannel
import com.melody.downloader.model.Mp3Quality
import com.melody.downloader.model.Mp4Quality
import com.melody.downloader.model.VideoPreview
import com.yausername.aria2c.Aria2c
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.mapper.VideoFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

data class EngineUpdateResult(
    val updated: Boolean,
    val message: String,
    val version: String
)

object MelodyDownloadEngine {
    private val initMutex = Mutex()
    @Volatile
    private var initialized = false
    @Volatile
    var ffmpegReady: Boolean = false
        private set
    @Volatile
    var aria2cReady: Boolean = false
        private set

    suspend fun ensureInitialized(context: Context) {
        if (initialized) return
        initMutex.withLock {
            if (initialized) return
            withContext(Dispatchers.IO) {
                val appCtx = context.applicationContext
                YoutubeDL.getInstance().init(appCtx)
                aria2cReady = try {
                    Aria2c.getInstance().init(appCtx)
                    true
                } catch (_: Throwable) {
                    false
                }
                // Standalone slim arm64-v8a static libffmpeg.so bundled directly in jniLibs
                val slimFfmpeg = File(appCtx.applicationInfo.nativeLibraryDir, "libffmpeg.so")
                ffmpegReady = slimFfmpeg.exists() && slimFfmpeg.length() > 0L
                initialized = true
            }
        }
    }

    suspend fun getEngineVersion(context: Context): String = withContext(Dispatchers.IO) {
        try {
            ensureInitialized(context)
            YoutubeDL.getInstance().version(context.applicationContext) ?: "Unknown"
        } catch (_: Exception) {
            "Not ready"
        }
    }

    suspend fun updateEngine(
        context: Context,
        channel: EngineChannel
    ): EngineUpdateResult = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val appCtx = context.applicationContext
        val ytChannel = when (channel) {
            EngineChannel.STABLE -> YoutubeDL.UpdateChannel.STABLE
            EngineChannel.NIGHTLY -> YoutubeDL.UpdateChannel.NIGHTLY
        }
        try {
            val status = YoutubeDL.getInstance().updateYoutubeDL(appCtx, ytChannel)
            val newVersion = YoutubeDL.getInstance().version(appCtx) ?: "Unknown"
            when (status) {
                YoutubeDL.UpdateStatus.DONE -> EngineUpdateResult(
                    updated = true,
                    message = "Updated yt-dlp to $newVersion (${channel.label}).",
                    version = newVersion
                )
                YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> EngineUpdateResult(
                    updated = false,
                    message = "yt-dlp $newVersion is already up to date.",
                    version = newVersion
                )
                null -> EngineUpdateResult(
                    updated = false,
                    message = "Could not check for updates right now.",
                    version = newVersion
                )
            }
        } catch (exc: Exception) {
            val ver = try {
                YoutubeDL.getInstance().version(appCtx) ?: "Unknown"
            } catch (_: Exception) {
                "Unknown"
            }
            EngineUpdateResult(
                updated = false,
                message = "Update failed: ${friendlyError(exc)}",
                version = ver
            )
        }
    }

    suspend fun fetchPreview(context: Context, url: String): VideoPreview = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val strategies = listOf<String?>(
            null,
            "youtube:player_client=android,web",
            "youtube:player_client=ios,android"
        )
        var lastError: Exception? = null
        for (clientArg in strategies) {
            try {
                val request = YoutubeDLRequest(url).apply {
                    addOption("--no-playlist")
                    addOption("--no-warnings")
                    addOption("--socket-timeout", "20")
                    if (clientArg != null) {
                        addOption("--extractor-args", clientArg)
                    }
                }
                val info = YoutubeDL.getInstance().getInfo(request)
                val formats = info.formats.orEmpty()
                val (availableQualities, estimatedSizes) = analyzeVideoFormats(formats)

                return@withContext VideoPreview(
                    url = url,
                    title = info.title?.takeIf { it.isNotBlank() } ?: "YouTube Video",
                    uploader = info.uploader?.takeIf { it.isNotBlank() } ?: "YouTube Creator",
                    durationSeconds = info.duration.toLong().coerceAtLeast(0L),
                    viewCount = info.viewCount?.toLongOrNull() ?: 0L,
                    thumbnailUrl = info.thumbnail ?: "",
                    isLive = false,
                    availableVideoQualities = availableQualities,
                    estimatedMp4SizesBytes = estimatedSizes
                )
            } catch (exc: Exception) {
                lastError = exc
            }
        }
        throw IllegalStateException(friendlyError(lastError))
    }

    /**
     * Inspect yt-dlp format list to detect available MP4 resolutions and estimate
     * merged video+audio sizes for each quality tier.
     */
    private fun analyzeVideoFormats(
        formats: List<VideoFormat>
    ): Pair<List<Mp4Quality>, Map<Mp4Quality, Long>> {
        if (formats.isEmpty()) {
            return Mp4Quality.entries to emptyMap()
        }

        // Best audio-only stream size (to add to video-only streams when estimating merged MP4 size)
        val bestAudioSize = formats
            .filter { f ->
                val vcodec = f.vcodec.orEmpty()
                val acodec = f.acodec.orEmpty()
                (vcodec.isBlank() || vcodec == "none") && acodec.isNotBlank() && acodec != "none"
            }
            .mapNotNull { formatSize(it) }
            .maxOrNull() ?: 0L

        val videoFormats = formats.filter { f ->
            val vcodec = f.vcodec.orEmpty()
            vcodec.isNotBlank() && vcodec != "none" && f.height > 0
        }

        if (videoFormats.isEmpty()) {
            return Mp4Quality.entries to emptyMap()
        }

        val available = mutableListOf<Mp4Quality>()
        val sizeMap = mutableMapOf<Mp4Quality, Long>()

        for (quality in Mp4Quality.entries) {
            val matching = videoFormats.filter { it.height <= quality.maxHeight && it.height >= quality.maxHeight - 160 }
            val anyAtOrAbove = videoFormats.any { it.height in (quality.maxHeight - 160)..(quality.maxHeight + 80) }
            if (matching.isNotEmpty() || anyAtOrAbove) {
                available += quality
                val candidate = matching
                    .sortedWith(
                        compareByDescending<VideoFormat> { it.ext.equals("mp4", ignoreCase = true) }
                            .thenByDescending { it.height }
                            .thenByDescending { formatSize(it) ?: 0L }
                    )
                    .firstOrNull()
                if (candidate != null) {
                    val vSize = formatSize(candidate)
                    if (vSize != null && vSize > 0L) {
                        val hasAudio = candidate.acodec.let { !it.isNullOrBlank() && it != "none" }
                        sizeMap[quality] = if (hasAudio) vSize else vSize + bestAudioSize
                    }
                }
            }
        }

        // Ensure at least one fallback resolution is always selectable.
        if (available.isEmpty()) {
            val maxH = videoFormats.maxOfOrNull { it.height } ?: 720
            val fallback = Mp4Quality.entries.firstOrNull { it.maxHeight <= maxH } ?: Mp4Quality.LOW_360
            available += fallback
        }

        return available to sizeMap
    }

    private fun formatSize(fmt: VideoFormat): Long? {
        if (fmt.fileSize > 0L) return fmt.fileSize
        if (fmt.fileSizeApproximate > 0L) return fmt.fileSizeApproximate
        return null
    }

    fun executeDownload(
        context: Context,
        processId: String,
        url: String,
        format: DownloadFormat,
        mp3Quality: Mp3Quality,
        mp4Quality: Mp4Quality,
        settings: AppSettings,
        workDir: File,
        onProgress: (percent: Float, etaSeconds: Long, stageText: String) -> Unit
    ): File {
        if (!workDir.exists()) workDir.mkdirs()

        // Prioritize fast mobile streams + aria2c multi-connection download first, with safe fallbacks.
        val strategies = listOf(
            Strategy(
                label = "android_web_aria2",
                extractorArgs = "youtube:player_client=android,web",
                forceProgressiveMp4 = false,
                useAria2c = aria2cReady
            ),
            Strategy(
                label = "default_builtin",
                extractorArgs = null,
                forceProgressiveMp4 = false,
                useAria2c = false
            ),
            Strategy(
                label = "ios_fallback",
                extractorArgs = "youtube:player_client=ios,android",
                forceProgressiveMp4 = (format == DownloadFormat.MP4),
                useAria2c = false
            )
        )

        var lastError: Exception? = null
        for ((index, strategy) in strategies.withIndex()) {
            if (index > 0) {
                workDir.listFiles()?.forEach { it.deleteRecursively() }
                onProgress(5f, -1L, "Retrying with backup stream…")
            }

            try {
                val request = buildDownloadRequest(
                    url = url,
                    format = format,
                    mp3Quality = mp3Quality,
                    mp4Quality = mp4Quality,
                    settings = settings,
                    workDir = workDir,
                    strategy = strategy
                )

                YoutubeDL.getInstance().execute(
                    request,
                    processId
                ) { progress, etaInSeconds, line ->
                    val lower = line.lowercase()
                    val stage = when {
                        lower.contains("[extractaudio]") || lower.contains("converting") ->
                            "Converting to MP3…"
                        lower.contains("[merger]") || lower.contains("merging") ->
                            "Merging video & audio…"
                        lower.contains("[embedthumbnail]") || lower.contains("[metadata]") ->
                            "Embedding tags…"
                        lower.contains("ffmpeg") && format == DownloadFormat.MP3 ->
                            "Converting to MP3…"
                        format == DownloadFormat.MP3 -> "Downloading audio…"
                        else -> "Downloading video…"
                    }
                    val pct = when {
                        progress >= 0f -> {
                            if (stage.startsWith("Converting") || stage.startsWith("Merging")) {
                                92f.coerceAtLeast(progress.coerceIn(0f, 100f))
                            } else {
                                (progress.coerceIn(0f, 100f) * 0.9f)
                            }
                        }
                        stage.startsWith("Converting") || stage.startsWith("Merging") -> 94f
                        stage.startsWith("Embedding") -> 97f
                        else -> -1f
                    }
                    onProgress(pct, etaInSeconds, stage)
                }

                val candidates = workDir.listFiles()
                    ?.filter { file ->
                        file.isFile &&
                            file.length() > 0L &&
                            !file.name.endsWith(".part", ignoreCase = true) &&
                            !file.name.endsWith(".ytdl", ignoreCase = true) &&
                            !file.name.endsWith(".temp", ignoreCase = true) &&
                            !file.name.endsWith(".jpg", ignoreCase = true) &&
                            !file.name.endsWith(".webp", ignoreCase = true) &&
                            !file.name.endsWith(".png", ignoreCase = true)
                    }
                    .orEmpty()

                if (candidates.isNotEmpty()) {
                    val expectedExt = format.extension
                    val preferred = candidates.filter { it.extension.equals(expectedExt, ignoreCase = true) }
                    return (preferred.ifEmpty { candidates }).maxByOrNull { it.length() }!!
                }
                lastError = IllegalStateException("Download completed but output file was empty.")
            } catch (exc: Exception) {
                if (exc is YoutubeDL.CanceledException ||
                    exc.message?.contains("cancel", ignoreCase = true) == true
                ) {
                    throw exc
                }
                lastError = exc
            }
        }
        throw IllegalStateException(friendlyError(lastError))
    }

    private fun buildDownloadRequest(
        url: String,
        format: DownloadFormat,
        mp3Quality: Mp3Quality,
        mp4Quality: Mp4Quality,
        settings: AppSettings,
        workDir: File,
        strategy: Strategy
    ): YoutubeDLRequest {
        val outputTemplate = File(workDir, "%(title).110s.%(ext)s").absolutePath
        return YoutubeDLRequest(url).apply {
            addOption("--no-playlist")
            addOption("--no-mtime")
            addOption("--newline")
            addOption("--retries", "3")
            addOption("--fragment-retries", "3")
            addOption("--socket-timeout", "20")
            addOption("--concurrent-fragments", "8")
            addOption("--http-chunk-size", "10M")
            addOption("--buffer-size", "16K")
            addOption("--force-ipv4")
            addOption("--restrict-filenames")
            addOption("-o", outputTemplate)

            if (strategy.useAria2c) {
                addOption("--downloader", "libaria2c.so")
                addOption(
                    "--downloader-args",
                    "aria2c:-x 16 -s 16 -k 1M --file-allocation=none --max-connection-per-server=16"
                )
            }

            strategy.extractorArgs?.let {
                addOption("--extractor-args", it)
            }

            if (format == DownloadFormat.MP3) {
                addOption("-f", "bestaudio/best")
                addOption("-x")
                addOption("--audio-format", "mp3")
                addOption("--audio-quality", "${mp3Quality.bitrate}K")
                if (settings.embedThumbnailAndMetadata && ffmpegReady) {
                    addOption("--embed-metadata")
                    addOption("--embed-thumbnail")
                }
            } else {
                // Step-down MP4 quality selector: highest requested height -> lower heights -> best available
                val h = mp4Quality.maxHeight
                if (strategy.forceProgressiveMp4 || !ffmpegReady) {
                    addOption(
                        "-f",
                        "best[height<=$h][ext=mp4]/18/best[height<=720][ext=mp4]/best[ext=mp4]/best"
                    )
                } else {
                    addOption(
                        "-f",
                        "bestvideo[height<=$h][ext=mp4]+bestaudio[ext=m4a]/" +
                            "bestvideo[height<=$h]+bestaudio/" +
                            "best[height<=$h][ext=mp4]/" +
                            "best[height<=$h]/" +
                            "bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]/" +
                            "bestvideo[height<=480][ext=mp4]+bestaudio[ext=m4a]/" +
                            "best[ext=mp4]/best"
                    )
                    addOption("--merge-output-format", "mp4")
                }
            }
        }
    }

    fun cancel(processId: String) {
        try {
            YoutubeDL.getInstance().destroyProcessById(processId)
        } catch (_: Exception) {
            // Already stopped
        }
    }

    fun workRootDir(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.cacheDir
        return File(base, "melody_work").apply { if (!exists()) mkdirs() }
    }

    fun clearTempCache(context: Context): Long {
        val root = workRootDir(context)
        val freed = directorySize(root) + directorySize(context.cacheDir)
        root.listFiles()?.forEach { it.deleteRecursively() }
        context.cacheDir.listFiles()?.forEach { child ->
            if (child.name != "image_cache") {
                child.deleteRecursively()
            }
        }
        return freed
    }

    private fun directorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun friendlyError(exc: Throwable?): String {
        val raw = exc?.message ?: return "Could not download this YouTube URL."
        val lower = raw.lowercase()
        return when {
            lower.contains("sign in to confirm") || lower.contains("not a bot") ->
                "YouTube requested verification. Try updating yt-dlp in Settings or switch Wi-Fi/mobile data."
            lower.contains("video unavailable") || lower.contains("private video") ->
                "This video is unavailable or private. Please check the URL."
            lower.contains("age-restricted") || lower.contains("confirm your age") ->
                "This video is age-restricted and cannot be downloaded without signing in."
            lower.contains("live event") || lower.contains("is live") ->
                "Live streams cannot be downloaded while currently broadcasting."
            lower.contains("unable to resolve host") || lower.contains("network") ->
                "No internet connection. Please check your connection and try again."
            lower.contains("no space left") ->
                "Not enough storage space on your device."
            lower.contains("copyright") ->
                "This video is blocked due to copyright restrictions."
            else -> raw.lineSequence()
                .lastOrNull { it.contains("ERROR", ignoreCase = true) }
                ?.replace(Regex("""^.*ERROR:\s*"""), "")
                ?.take(180)
                ?: raw.take(180)
        }
    }

    private data class Strategy(
        val label: String,
        val extractorArgs: String?,
        val forceProgressiveMp4: Boolean,
        val useAria2c: Boolean = false
    )
}
