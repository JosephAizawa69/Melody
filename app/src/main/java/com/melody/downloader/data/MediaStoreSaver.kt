package com.melody.downloader.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import com.melody.downloader.model.AppSettings
import com.melody.downloader.model.DownloadFormat
import com.melody.downloader.model.SaveFolderMode
import com.melody.downloader.model.UrlUtils
import java.io.File
import java.io.FileInputStream

data class SavedMediaResult(
    val uriString: String,
    val displayPath: String,
    val sizeBytes: Long
)

object MediaStoreSaver {

    fun saveToDevice(
        context: Context,
        sourceFile: File,
        title: String,
        format: DownloadFormat,
        settings: AppSettings
    ): SavedMediaResult {
        val ext = sourceFile.extension.lowercase().ifBlank { format.extension }
        val mimeType = when (ext) {
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "opus" -> "audio/opus"
            "webm" -> if (format == DownloadFormat.MP3) "audio/webm" else "video/webm"
            else -> "video/mp4"
        }
        val baseName = UrlUtils.sanitizeFileName(title, fallback = "melody_${System.currentTimeMillis()}")
        val displayName = "$baseName.$ext"

        // 1. Custom SAF folder (if chosen and still accessible)
        if (settings.saveFolderMode == SaveFolderMode.CUSTOM && settings.customFolderUri.isNotBlank()) {
            val savedCustom = trySaveToSafFolder(context, sourceFile, displayName, mimeType, settings)
            if (savedCustom != null) return savedCustom
        }

        // 2. Android 10+ Scoped Storage MediaStore (atomic IS_PENDING pattern)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return saveWithMediaStoreQ(context, sourceFile, displayName, mimeType, format, settings.saveFolderMode)
        }

        // 3. Android 7–9 Legacy Public Folder + MediaScanner
        return saveLegacyPreQ(context, sourceFile, displayName, mimeType, format, settings.saveFolderMode)
    }

    private fun trySaveToSafFolder(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String,
        settings: AppSettings
    ): SavedMediaResult? {
        return try {
            val treeUri = Uri.parse(settings.customFolderUri)
            val folder = DocumentFile.fromTreeUri(context, treeUri) ?: return null
            if (!folder.canWrite()) return null

            // Avoid overwriting if a file with identical name exists.
            val uniqueName = if (folder.findFile(displayName) != null) {
                val stem = displayName.substringBeforeLast('.')
                val ext = displayName.substringAfterLast('.', "")
                "${stem}_${System.currentTimeMillis() % 10000}.$ext"
            } else {
                displayName
            }

            val doc = folder.createFile(mimeType, uniqueName) ?: return null
            val out = context.contentResolver.openOutputStream(doc.uri) ?: return null
            out.use { output ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
            val label = settings.customFolderLabel.ifBlank { folder.name ?: "Custom Folder" }
            SavedMediaResult(
                uriString = doc.uri.toString(),
                displayPath = "$label/$uniqueName",
                sizeBytes = sourceFile.length()
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun saveWithMediaStoreQ(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String,
        format: DownloadFormat,
        folderMode: SaveFolderMode
    ): SavedMediaResult {
        val resolver = context.contentResolver
        val (collection, relativePath, labelPrefix) = if (folderMode == SaveFolderMode.SPLIT) {
            if (format == DownloadFormat.MP3) {
                Triple(
                    MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                    "${Environment.DIRECTORY_MUSIC}/Melody",
                    "Music/Melody"
                )
            } else {
                Triple(
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                    "${Environment.DIRECTORY_MOVIES}/Melody",
                    "Movies/Melody"
                )
            }
        } else {
            Triple(
                MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                "${Environment.DIRECTORY_DOWNLOADS}/Melody",
                "Downloads/Melody"
            )
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val itemUri = resolver.insert(collection, values)
            ?: throw IllegalStateException("Could not create destination file in $labelPrefix.")

        try {
            val out = resolver.openOutputStream(itemUri)
                ?: throw IllegalStateException("Could not open output stream for $displayName.")
            out.use { output ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
            val doneValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(itemUri, doneValues, null, null)
        } catch (exc: Exception) {
            resolver.delete(itemUri, null, null)
            throw exc
        }

        return SavedMediaResult(
            uriString = itemUri.toString(),
            displayPath = "$labelPrefix/$displayName",
            sizeBytes = sourceFile.length()
        )
    }

    @Suppress("DEPRECATION")
    private fun saveLegacyPreQ(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String,
        format: DownloadFormat,
        folderMode: SaveFolderMode
    ): SavedMediaResult {
        val (baseType, labelPrefix) = if (folderMode == SaveFolderMode.SPLIT) {
            if (format == DownloadFormat.MP3) {
                Environment.DIRECTORY_MUSIC to "Music/Melody"
            } else {
                Environment.DIRECTORY_MOVIES to "Movies/Melody"
            }
        } else {
            Environment.DIRECTORY_DOWNLOADS to "Downloads/Melody"
        }

        val targetDir = File(Environment.getExternalStoragePublicDirectory(baseType), "Melody")
        if (!targetDir.exists()) targetDir.mkdirs()

        var targetFile = File(targetDir, displayName)
        if (targetFile.exists()) {
            val stem = displayName.substringBeforeLast('.')
            val ext = displayName.substringAfterLast('.', "")
            targetFile = File(targetDir, "${stem}_${System.currentTimeMillis() % 10000}.$ext")
        }

        sourceFile.copyTo(targetFile, overwrite = true)

        MediaScannerConnection.scanFile(
            context,
            arrayOf(targetFile.absolutePath),
            arrayOf(mimeType),
            null
        )

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            targetFile
        )

        return SavedMediaResult(
            uriString = uri.toString(),
            displayPath = "$labelPrefix/${targetFile.name}",
            sizeBytes = targetFile.length()
        )
    }
}
