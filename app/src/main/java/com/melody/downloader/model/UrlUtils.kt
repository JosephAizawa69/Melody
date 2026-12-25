package com.melody.downloader.model

import java.net.URI
import java.util.Locale

object UrlUtils {
    private val URL_REGEX = Regex("""https?://[^\s<>"'()]+""", RegexOption.IGNORE_CASE)

    private val ALLOWED_HOSTS = setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "music.youtube.com",
        "youtu.be",
        "www.youtu.be",
        "youtube-nocookie.com",
        "www.youtube-nocookie.com"
    )

    /** Extract the first valid YouTube URL from pasted or shared text. */
    fun extractYouTubeUrl(input: String?): String? {
        if (input.isNullOrBlank()) return null
        val trimmed = input.trim()
        if (isValidYouTubeUrl(trimmed)) return trimmed
        return URL_REGEX.findAll(trimmed)
            .map { it.value.trimEnd('.', ',', ';', ')', ']') }
            .firstOrNull { isValidYouTubeUrl(it) }
    }

    fun isValidYouTubeUrl(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank() || rawUrl.length > 2048) return false
        return try {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
            if (scheme != "http" && scheme != "https") return false
            val host = uri.host?.lowercase(Locale.US) ?: return false
            if (host !in ALLOWED_HOSTS) return false
            val path = uri.path.orEmpty()
            if (host == "youtu.be" || host == "www.youtu.be") {
                path.trim('/').isNotEmpty()
            } else {
                path.length > 1 || !uri.query.isNullOrBlank()
            }
        } catch (_: Exception) {
            false
        }
    }

    fun sanitizeFileName(raw: String, fallback: String = "melody_media"): String {
        val cleaned = raw
            .replace(Regex("""[\\/*?:"<>|\r\n\t]+"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '.')
        return (if (cleaned.isEmpty()) fallback else cleaned).take(120)
    }

    fun formatDuration(totalSeconds: Long): String {
        if (totalSeconds <= 0) return "0:00"
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return ""
        val units = arrayOf("B", "KB", "MB", "GB")
        var size = bytes.toDouble()
        var idx = 0
        while (size >= 1024.0 && idx < units.lastIndex) {
            size /= 1024.0
            idx++
        }
        return if (idx == 0) "$bytes B" else String.format(Locale.US, "%.1f %s", size, units[idx])
    }

    fun formatViews(views: Long): String {
        return when {
            views >= 1_000_000_000L -> String.format(Locale.US, "%.1fB views", views / 1_000_000_000.0)
            views >= 1_000_000L -> String.format(Locale.US, "%.1fM views", views / 1_000_000.0)
            views >= 1_000L -> String.format(Locale.US, "%.1fK views", views / 1_000.0)
            views > 0L -> "$views views"
            else -> ""
        }
    }

    fun formatEta(etaSeconds: Long): String {
        if (etaSeconds <= 0L || etaSeconds > 86_400L) return ""
        return "ETA ${formatDuration(etaSeconds)}"
    }
}
