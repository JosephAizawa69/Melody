package com.melody.downloader.engine

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.melody.downloader.MainActivity
import com.melody.downloader.MelodyApp
import com.melody.downloader.R
import com.melody.downloader.data.MediaStoreSaver
import com.melody.downloader.data.SettingsStore
import com.melody.downloader.model.DownloadFormat
import com.melody.downloader.model.DownloadItem
import com.melody.downloader.model.DownloadStatus
import com.melody.downloader.model.Mp3Quality
import com.melody.downloader.model.Mp4Quality
import com.melody.downloader.model.UrlUtils
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

class DownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Boolean>()
    private val activeCount = AtomicInteger(0)
    private lateinit var notificationManager: NotificationManager

    override fun onCreate() {
        super.onCreate()
        DownloadRepository.init(applicationContext)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                val jobId = intent.getStringExtra(EXTRA_JOB_ID)
                if (!jobId.isNullOrBlank()) {
                    MelodyDownloadEngine.cancel(jobId)
                    DownloadRepository.finishItem(jobId) {
                        it.copy(
                            status = DownloadStatus.CANCELLED,
                            stageText = "Cancelled",
                            etaSeconds = -1L
                        )
                    }
                    notificationManager.cancel(jobId.hashCode())
                }
                return START_NOT_STICKY
            }

            ACTION_START_DOWNLOAD -> {
                val jobId = intent.getStringExtra(EXTRA_JOB_ID) ?: return START_NOT_STICKY
                val url = intent.getStringExtra(EXTRA_URL) ?: return START_NOT_STICKY
                val formatName = intent.getStringExtra(EXTRA_FORMAT) ?: DownloadFormat.MP3.name
                val format = runCatching { DownloadFormat.valueOf(formatName) }.getOrDefault(DownloadFormat.MP3)
                val mp3Quality = runCatching {
                    Mp3Quality.valueOf(intent.getStringExtra(EXTRA_MP3_QUALITY) ?: Mp3Quality.BEST.name)
                }.getOrDefault(Mp3Quality.BEST)
                val mp4Quality = runCatching {
                    Mp4Quality.valueOf(intent.getStringExtra(EXTRA_MP4_QUALITY) ?: Mp4Quality.HD_720.name)
                }.getOrDefault(Mp4Quality.HD_720)
                val initialTitle = intent.getStringExtra(EXTRA_TITLE) ?: "YouTube Media"
                val uploader = intent.getStringExtra(EXTRA_UPLOADER) ?: ""
                val thumbnailUrl = intent.getStringExtra(EXTRA_THUMBNAIL) ?: ""
                val durationSeconds = intent.getLongExtra(EXTRA_DURATION, 0L)

                if (activeJobs.putIfAbsent(jobId, true) != null) {
                    return START_NOT_STICKY
                }

                val qualityLabel = if (format == DownloadFormat.MP3) mp3Quality.label else mp4Quality.label
                val initialItem = DownloadItem(
                    id = jobId,
                    url = url,
                    title = initialTitle,
                    uploader = uploader,
                    thumbnailUrl = thumbnailUrl,
                    durationSeconds = durationSeconds,
                    format = format,
                    qualityLabel = qualityLabel,
                    status = DownloadStatus.FETCHING,
                    stageText = "Starting yt-dlp…",
                    progress = 2f
                )
                DownloadRepository.upsert(initialItem)

                val fgNotification = buildProgressNotification(
                    jobId = jobId,
                    title = initialTitle,
                    text = "Starting download…",
                    progress = 0,
                    indeterminate = true
                )
                startForegroundSafe(FOREGROUND_NOTIF_ID, fgNotification)
                activeCount.incrementAndGet()

                serviceScope.launch {
                    runDownload(
                        jobId = jobId,
                        url = url,
                        format = format,
                        mp3Quality = mp3Quality,
                        mp4Quality = mp4Quality,
                        fallbackTitle = initialTitle
                    )
                }
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun runDownload(
        jobId: String,
        url: String,
        format: DownloadFormat,
        mp3Quality: Mp3Quality,
        mp4Quality: Mp4Quality,
        fallbackTitle: String
    ) {
        val settings = SettingsStore(applicationContext).current()
        val workDir = File(MelodyDownloadEngine.workRootDir(applicationContext), jobId)
        var resolvedTitle = fallbackTitle
        var lastNotifyMs = 0L

        try {
            MelodyDownloadEngine.ensureInitialized(applicationContext)

            // Fetch metadata if user tapped Download immediately without previewing.
            if (resolvedTitle == "YouTube Media" || resolvedTitle.isBlank()) {
                DownloadRepository.updateItem(jobId) {
                    it.copy(status = DownloadStatus.FETCHING, stageText = "Reading video info…", progress = 4f)
                }
                runCatching {
                    MelodyDownloadEngine.fetchPreview(applicationContext, url)
                }.onSuccess { preview ->
                    resolvedTitle = preview.title
                    DownloadRepository.updateItem(jobId) {
                        it.copy(
                            title = preview.title,
                            uploader = preview.uploader,
                            thumbnailUrl = preview.thumbnailUrl,
                            durationSeconds = preview.durationSeconds
                        )
                    }
                }
            }

            val outputFile = MelodyDownloadEngine.executeDownload(
                context = applicationContext,
                processId = jobId,
                url = url,
                format = format,
                mp3Quality = mp3Quality,
                mp4Quality = mp4Quality,
                settings = settings,
                workDir = workDir
            ) { pct, eta, stage ->
                val isProcessing = stage.startsWith("Converting") ||
                    stage.startsWith("Merging") ||
                    stage.startsWith("Embedding")
                DownloadRepository.updateItem(jobId) { item ->
                    val nextProgress = if (pct >= 0f) pct.coerceIn(0f, 99f) else item.progress
                    item.copy(
                        status = if (isProcessing) DownloadStatus.PROCESSING else DownloadStatus.DOWNLOADING,
                        stageText = stage,
                        progress = nextProgress,
                        etaSeconds = if (isProcessing) -1L else eta
                    )
                }

                val now = System.currentTimeMillis()
                if (settings.notificationsEnabled && (now - lastNotifyMs >= 450L || isProcessing)) {
                    lastNotifyMs = now
                    val intPct = if (pct >= 0f) pct.toInt().coerceIn(0, 100) else 0
                    val etaText = UrlUtils.formatEta(eta)
                    val subtitle = if (etaText.isNotEmpty() && !isProcessing) "$stage · $etaText" else stage
                    notificationManager.notify(
                        FOREGROUND_NOTIF_ID,
                        buildProgressNotification(
                            jobId = jobId,
                            title = resolvedTitle,
                            text = subtitle,
                            progress = intPct,
                            indeterminate = pct < 0f
                        )
                    )
                }
            }

            DownloadRepository.updateItem(jobId) {
                it.copy(status = DownloadStatus.PROCESSING, stageText = "Saving to device…", progress = 99f)
            }

            val saveTitle = if (resolvedTitle.isNotBlank() && resolvedTitle != "YouTube Media") {
                resolvedTitle
            } else {
                outputFile.nameWithoutExtension
            }
            val saved = MediaStoreSaver.saveToDevice(
                context = applicationContext,
                sourceFile = outputFile,
                title = saveTitle,
                format = format,
                settings = settings
            )

            DownloadRepository.finishItem(jobId) {
                it.copy(
                    title = saveTitle,
                    status = DownloadStatus.COMPLETED,
                    stageText = "Saved to ${saved.displayPath}",
                    progress = 100f,
                    etaSeconds = -1L,
                    fileSizeBytes = saved.sizeBytes,
                    savedUri = saved.uriString,
                    savedDisplayPath = saved.displayPath
                )
            }

            if (settings.notificationsEnabled) {
                notificationManager.notify(
                    jobId.hashCode(),
                    buildCompleteNotification(
                        title = saveTitle,
                        text = "${format.extension.uppercase()} · ${UrlUtils.formatBytes(saved.sizeBytes)} · Saved"
                    )
                )
            }
        } catch (exc: Exception) {
            val isCancelled = exc is YoutubeDL.CanceledException ||
                exc.message?.contains("cancel", ignoreCase = true) == true
            if (isCancelled) {
                DownloadRepository.finishItem(jobId) {
                    it.copy(status = DownloadStatus.CANCELLED, stageText = "Cancelled", etaSeconds = -1L)
                }
            } else {
                val message = MelodyDownloadEngine.friendlyError(exc)
                DownloadRepository.finishItem(jobId) {
                    it.copy(
                        status = DownloadStatus.FAILED,
                        stageText = "Failed",
                        errorMessage = message,
                        etaSeconds = -1L
                    )
                }
                if (settings.notificationsEnabled) {
                    notificationManager.notify(
                        jobId.hashCode(),
                        buildCompleteNotification(title = "Download failed", text = message)
                    )
                }
            }
        } finally {
            workDir.deleteRecursively()
            activeJobs.remove(jobId)
            if (activeCount.decrementAndGet() <= 0) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun startForegroundSafe(id: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(id, notification)
        }
    }

    private fun buildProgressNotification(
        jobId: String,
        title: String,
        text: String,
        progress: Int,
        indeterminate: Boolean
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cancelIntent = PendingIntent.getService(
            this,
            jobId.hashCode(),
            Intent(this, DownloadService::class.java).apply {
                action = ACTION_CANCEL
                putExtra(EXTRA_JOB_ID, jobId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, MelodyApp.CHANNEL_DOWNLOADS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setProgress(100, progress, indeterminate)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .addAction(0, "Cancel", cancelIntent)
            .build()
    }

    private fun buildCompleteNotification(title: String, text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, MelodyApp.CHANNEL_DOWNLOADS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        const val ACTION_START_DOWNLOAD = "com.melody.downloader.START_DOWNLOAD"
        const val ACTION_CANCEL = "com.melody.downloader.CANCEL_DOWNLOAD"
        const val EXTRA_JOB_ID = "extra_job_id"
        const val EXTRA_URL = "extra_url"
        const val EXTRA_FORMAT = "extra_format"
        const val EXTRA_MP3_QUALITY = "extra_mp3_quality"
        const val EXTRA_MP4_QUALITY = "extra_mp4_quality"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_UPLOADER = "extra_uploader"
        const val EXTRA_THUMBNAIL = "extra_thumbnail"
        const val EXTRA_DURATION = "extra_duration"
        private const val FOREGROUND_NOTIF_ID = 1001
    }
}
