package com.example.tvmusic.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class Listening(
    val playlists: Map<String, List<String>> = emptyMap(),
    val plays: Map<String, Int> = emptyMap(),
    /** Thời điểm app thấy bài lần đầu; 0 = đã có sẵn từ lần quét đầu tiên. */
    val added: Map<String, Long> = emptyMap()
)

/** Danh sách phát tự tạo, số lần nghe và ngày thêm bài. Lưu riêng trên từng máy. */
@Singleton
class PlaylistStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("listening", Context.MODE_PRIVATE)
    private val _data = MutableStateFlow(
        Listening(
            read("playlists") { o, k -> o.getJSONArray(k).let { a -> List(a.length()) { a.getString(it) } } },
            read("plays") { o, k -> o.getInt(k) },
            read("added") { o, k -> o.getLong(k) }
        )
    )
    val data = _data.asStateFlow()

    private fun <T> read(key: String, value: (JSONObject, String) -> T): Map<String, T> = runCatching {
        val json = JSONObject(prefs.getString(key, null) ?: "{}")
        json.keys().asSequence().associateWith { value(json, it) }
    }.getOrDefault(emptyMap())

    private fun savePlaylists(value: Map<String, List<String>>) {
        _data.value = _data.value.copy(playlists = value)
        val json = JSONObject()
        value.forEach { (name, ids) -> json.put(name, JSONArray(ids)) }
        prefs.edit().putString("playlists", json.toString()).apply()
    }

    fun addToPlaylist(name: String, trackId: String) {
        val key = name.trim()
        if (key.isEmpty()) return
        val current = _data.value.playlists
        savePlaylists(current + (key to (current[key].orEmpty() - trackId + trackId)))
    }

    fun createPlaylist(name: String) {
        val key = name.trim()
        val current = _data.value.playlists
        if (key.isNotEmpty() && key !in current) savePlaylists(current + (key to emptyList()))
    }

    fun removeFromPlaylist(name: String, trackId: String) {
        val current = _data.value.playlists
        savePlaylists(current + (name to (current[name].orEmpty() - trackId)))
    }

    fun deletePlaylist(name: String) = savePlaylists(_data.value.playlists - name)

    fun countPlay(trackId: String) {
        val plays = _data.value.plays.let { it + (trackId to (it[trackId] ?: 0) + 1) }
        _data.value = _data.value.copy(plays = plays)
        prefs.edit().putString("plays", JSONObject(plays).toString()).apply()
    }

    fun noteTracks(ids: List<String>) {
        if (ids.isEmpty()) return
        val known = _data.value.added
        val fresh = ids.filterNot(known::containsKey)
        if (fresh.isEmpty()) return
        val time = if (known.isEmpty()) 0L else System.currentTimeMillis()
        val added = known + fresh.associateWith { time }
        _data.value = _data.value.copy(added = added)
        prefs.edit().putString("added", JSONObject(added).toString()).apply()
    }
}
