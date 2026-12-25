package com.melody.downloader.data

import android.content.Context
import com.melody.downloader.model.DownloadFormat
import com.melody.downloader.model.DownloadItem
import com.melody.downloader.model.DownloadStatus
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class HistoryStore(private val context: Context) {
    private val file: File
        get() = File(context.filesDir, "download_history.json")

    @Synchronized
    fun load(): List<DownloadItem> {
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText())
            val items = mutableListOf<DownloadItem>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val format = try {
                    DownloadFormat.valueOf(obj.optString("format", "MP3"))
                } catch (_: Exception) {
                    DownloadFormat.MP3
                }
                val status = try {
                    DownloadStatus.valueOf(obj.optString("status", "COMPLETED"))
                } catch (_: Exception) {
                    DownloadStatus.COMPLETED
                }
                // Only keep terminal states from disk on fresh app launch.
                if (status == DownloadStatus.QUEUED ||
                    status == DownloadStatus.FETCHING ||
                    status == DownloadStatus.DOWNLOADING ||
                    status == DownloadStatus.PROCESSING
                ) {
                    continue
                }
                items += DownloadItem(
                    id = obj.optString("id"),
                    url = obj.optString("url"),
                    title = obj.optString("title", "YouTube Media"),
                    uploader = obj.optString("uploader"),
                    thumbnailUrl = obj.optString("thumbnailUrl"),
                    durationSeconds = obj.optLong("durationSeconds", 0L),
                    format = format,
                    qualityLabel = obj.optString("qualityLabel"),
                    status = status,
                    stageText = obj.optString("stageText"),
                    progress = obj.optDouble("progress", 100.0).toFloat(),
                    fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
                    savedUri = obj.optString("savedUri"),
                    savedDisplayPath = obj.optString("savedDisplayPath"),
                    errorMessage = obj.optString("errorMessage"),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            }
            items.sortedByDescending { it.createdAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun save(items: List<DownloadItem>) {
        try {
            val array = JSONArray()
            items
                .filter {
                    it.status == DownloadStatus.COMPLETED ||
                        it.status == DownloadStatus.FAILED ||
                        it.status == DownloadStatus.CANCELLED
                }
                .take(60)
                .forEach { item ->
                    val obj = JSONObject()
                        .put("id", item.id)
                        .put("url", item.url)
                        .put("title", item.title)
                        .put("uploader", item.uploader)
                        .put("thumbnailUrl", item.thumbnailUrl)
                        .put("durationSeconds", item.durationSeconds)
                        .put("format", item.format.name)
                        .put("qualityLabel", item.qualityLabel)
                        .put("status", item.status.name)
                        .put("stageText", item.stageText)
                        .put("progress", item.progress.toDouble())
                        .put("fileSizeBytes", item.fileSizeBytes)
                        .put("savedUri", item.savedUri)
                        .put("savedDisplayPath", item.savedDisplayPath)
                        .put("errorMessage", item.errorMessage)
                        .put("createdAt", item.createdAt)
                    array.put(obj)
                }
            file.writeText(array.toString())
        } catch (_: Exception) {
            // Non-critical persistence error
        }
    }

    @Synchronized
    fun clear() {
        if (file.exists()) {
            file.delete()
        }
    }
}
