package com.melody.downloader.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.melody.downloader.model.AccentPreset
import com.melody.downloader.model.AppSettings
import com.melody.downloader.model.DownloadFormat
import com.melody.downloader.model.EngineChannel
import com.melody.downloader.model.Mp3Quality
import com.melody.downloader.model.Mp4Quality
import com.melody.downloader.model.RefreshRateMode
import com.melody.downloader.model.SaveFolderMode
import com.melody.downloader.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.melodyDataStore: DataStore<Preferences> by preferencesDataStore(name = "melody_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val ANIMATED_WAVE = booleanPreferencesKey("animated_wave_header")
        val REFRESH_RATE_MODE = stringPreferencesKey("refresh_rate_mode")

        val DEFAULT_FORMAT = stringPreferencesKey("default_format")
        val DEFAULT_MP3_QUALITY = stringPreferencesKey("default_mp3_quality")
        val DEFAULT_MP4_QUALITY = stringPreferencesKey("default_mp4_quality")
        val SHOW_ESTIMATED_SIZE = booleanPreferencesKey("show_estimated_size")
        val SAVE_FOLDER_MODE = stringPreferencesKey("save_folder_mode")
        val CUSTOM_FOLDER_URI = stringPreferencesKey("custom_folder_uri")
        val CUSTOM_FOLDER_LABEL = stringPreferencesKey("custom_folder_label")
        val EMBED_METADATA = booleanPreferencesKey("embed_thumbnail_metadata")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only_downloads")
        val AUTO_PASTE = booleanPreferencesKey("auto_paste_clipboard")

        val ENGINE_CHANNEL = stringPreferencesKey("engine_channel")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_engine_updates")

        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val settingsFlow: Flow<AppSettings> = context.melodyDataStore.data.map { prefs ->
        readSettings(prefs)
    }

    suspend fun current(): AppSettings = settingsFlow.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.melodyDataStore.edit { prefs ->
            val updated = transform(readSettings(prefs))
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.ACCENT_PRESET] = updated.accentPreset.name
            prefs[Keys.ANIMATED_WAVE] = updated.animatedWaveHeader
            prefs[Keys.REFRESH_RATE_MODE] = updated.refreshRateMode.name
            prefs[Keys.DEFAULT_FORMAT] = updated.defaultFormat.name
            prefs[Keys.DEFAULT_MP3_QUALITY] = updated.defaultMp3Quality.name
            prefs[Keys.DEFAULT_MP4_QUALITY] = updated.defaultMp4Quality.name
            prefs[Keys.SHOW_ESTIMATED_SIZE] = updated.showEstimatedSize
            prefs[Keys.SAVE_FOLDER_MODE] = updated.saveFolderMode.name
            prefs[Keys.CUSTOM_FOLDER_URI] = updated.customFolderUri
            prefs[Keys.CUSTOM_FOLDER_LABEL] = updated.customFolderLabel
            prefs[Keys.EMBED_METADATA] = updated.embedThumbnailAndMetadata
            prefs[Keys.WIFI_ONLY] = updated.wifiOnlyDownloads
            prefs[Keys.AUTO_PASTE] = updated.autoPasteClipboard
            prefs[Keys.ENGINE_CHANNEL] = updated.engineChannel.name
            prefs[Keys.AUTO_CHECK_UPDATES] = updated.autoCheckEngineUpdates
            prefs[Keys.NOTIFICATIONS_ENABLED] = updated.notificationsEnabled
        }
    }

    private fun readSettings(prefs: Preferences): AppSettings = AppSettings(
        themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.LIGHT),
        accentPreset = enumOrDefault(prefs[Keys.ACCENT_PRESET], AccentPreset.ELECTRIC_BLUE),
        animatedWaveHeader = prefs[Keys.ANIMATED_WAVE] ?: true,
        refreshRateMode = enumOrDefault(prefs[Keys.REFRESH_RATE_MODE], RefreshRateMode.MAX),
        defaultFormat = enumOrDefault(prefs[Keys.DEFAULT_FORMAT], DownloadFormat.MP3),
        defaultMp3Quality = enumOrDefault(prefs[Keys.DEFAULT_MP3_QUALITY], Mp3Quality.BEST),
        defaultMp4Quality = enumOrDefault(prefs[Keys.DEFAULT_MP4_QUALITY], Mp4Quality.FHD_1080),
        showEstimatedSize = prefs[Keys.SHOW_ESTIMATED_SIZE] ?: true,
        saveFolderMode = enumOrDefault(prefs[Keys.SAVE_FOLDER_MODE], SaveFolderMode.DOWNLOADS),
        customFolderUri = prefs[Keys.CUSTOM_FOLDER_URI] ?: "",
        customFolderLabel = prefs[Keys.CUSTOM_FOLDER_LABEL] ?: "",
        embedThumbnailAndMetadata = prefs[Keys.EMBED_METADATA] ?: true,
        wifiOnlyDownloads = prefs[Keys.WIFI_ONLY] ?: false,
        autoPasteClipboard = prefs[Keys.AUTO_PASTE] ?: false,
        engineChannel = enumOrDefault(prefs[Keys.ENGINE_CHANNEL], EngineChannel.STABLE),
        autoCheckEngineUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: false,
        notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
    )

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, fallback: T): T {
        if (name.isNullOrBlank()) return fallback
        return try {
            enumValueOf<T>(name)
        } catch (_: Exception) {
            fallback
        }
    }
}
