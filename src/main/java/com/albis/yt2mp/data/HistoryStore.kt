package com.albis.yt2mp.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** One finished download, kept so it can be fetched again with a tap. */
data class HistoryEntry(
    val title: String,
    val url: String,
    /** "M4A", "MP3", "720p"… */
    val label: String,
    val isAudio: Boolean,
    val at: Long,
)

/**
 * The downloads list. A small JSON file in the app's private folder: nothing
 * leaves the phone, and clearing it is deleting one file.
 */
object HistoryStore {

    private const val MAX = 200

    private val _entries = MutableStateFlow<List<HistoryEntry>>(emptyList())
    val entries: StateFlow<List<HistoryEntry>> = _entries

    @Volatile
    private var loaded = false

    /** Off when the person asked not to keep a list. */
    @Volatile
    var enabled = true

    private fun file(context: Context) = File(context.applicationContext.filesDir, "history.json")

    @Synchronized
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        _entries.value = runCatching {
            val array = JSONArray(file(context).readText())
            List(array.length()) { i ->
                val o = array.getJSONObject(i)
                HistoryEntry(
                    title = o.getString("title"),
                    url = o.getString("url"),
                    label = o.getString("label"),
                    isAudio = o.getBoolean("audio"),
                    at = o.getLong("at"),
                )
            }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun add(context: Context, entry: HistoryEntry) {
        if (!enabled) return
        load(context)
        // The same link and format downloaded again moves to the top instead
        // of stacking up.
        val next = (listOf(entry) + _entries.value.filterNot {
            it.url == entry.url && it.label == entry.label
        }).take(MAX)
        _entries.value = next
        save(context, next)
    }

    @Synchronized
    fun remove(context: Context, entry: HistoryEntry) {
        load(context)
        val next = _entries.value - entry
        _entries.value = next
        save(context, next)
    }

    @Synchronized
    fun clear(context: Context) {
        load(context)
        _entries.value = emptyList()
        file(context).delete()
    }

    private fun save(context: Context, list: List<HistoryEntry>) {
        runCatching {
            val array = JSONArray()
            list.forEach {
                array.put(
                    JSONObject()
                        .put("title", it.title).put("url", it.url).put("label", it.label)
                        .put("audio", it.isAudio).put("at", it.at),
                )
            }
            file(context).writeText(array.toString())
        }
    }
}
