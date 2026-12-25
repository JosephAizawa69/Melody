package com.melody.downloader.engine

import android.content.Context
import com.melody.downloader.data.HistoryStore
import com.melody.downloader.model.DownloadItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object DownloadRepository {
    private var historyStore: HistoryStore? = null
    private val _items = MutableStateFlow<List<DownloadItem>>(emptyList())
    val items: StateFlow<List<DownloadItem>> = _items.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (historyStore != null) return
        val store = HistoryStore(context.applicationContext)
        historyStore = store
        _items.value = store.load()
    }

    fun upsert(item: DownloadItem) {
        _items.update { current ->
            val index = current.indexOfFirst { it.id == item.id }
            val next = if (index >= 0) {
                current.toMutableList().apply { set(index, item) }
            } else {
                listOf(item) + current
            }
            next
        }
        persist()
    }

    fun updateItem(id: String, transform: (DownloadItem) -> DownloadItem) {
        _items.update { current ->
            current.map { if (it.id == id) transform(it) else it }
        }
    }

    fun finishItem(id: String, transform: (DownloadItem) -> DownloadItem) {
        updateItem(id, transform)
        persist()
    }

    fun remove(id: String) {
        _items.update { current -> current.filterNot { it.id == id } }
        persist()
    }

    fun clearHistory() {
        _items.update { current ->
            current.filter {
                it.status == com.melody.downloader.model.DownloadStatus.QUEUED ||
                    it.status == com.melody.downloader.model.DownloadStatus.FETCHING ||
                    it.status == com.melody.downloader.model.DownloadStatus.DOWNLOADING ||
                    it.status == com.melody.downloader.model.DownloadStatus.PROCESSING
            }
        }
        persist()
    }

    private fun persist() {
        historyStore?.save(_items.value)
    }
}
