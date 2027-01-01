package com.example.tvmusic.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Lời đã tải (lưu trên máy) và cấu hình script lưu lời. Mã bí mật chỉ nằm trên thiết bị. */
@Singleton
class LyricsStore @Inject constructor(@ApplicationContext context: Context) {
    private val lyricsPrefs = context.getSharedPreferences("lyrics_saved", Context.MODE_PRIVATE)
    private val config = context.getSharedPreferences("lyrics_config", Context.MODE_PRIVATE)
    private val _saved = MutableStateFlow(lyricsPrefs.all.mapValues { it.value.toString() })
    val saved = _saved.asStateFlow()

    val scriptUrl: String get() = config.getString("url", "").orEmpty()
    val secret: String get() = config.getString("secret", "").orEmpty()

    private val translations = context.getSharedPreferences("lyrics_vi", Context.MODE_PRIVATE)
    private val _vi = MutableStateFlow(translations.all.mapValues { it.value.toString() })
    val vi = _vi.asStateFlow()
    /** 0 = lời gốc, 1 = tiếng Việt, 2 = song ngữ. */
    private val _mode = MutableStateFlow(config.getInt("mode", 2))
    val mode = _mode.asStateFlow()

    fun setMode(value: Int) {
        config.edit().putInt("mode", value).apply()
        _mode.value = value
    }

    fun putTranslation(trackId: String, text: String) {
        translations.edit().putString(trackId, text).apply()
        _vi.value = _vi.value + (trackId to text)
    }

    var autoTranslate: Boolean
        get() = config.getBoolean("autoTranslate", true)
        set(value) = config.edit().putBoolean("autoTranslate", value).apply()

    fun setConfig(url: String, secret: String) {
        config.edit().putString("url", url.trim()).putString("secret", secret.trim()).apply()
    }

    // id đã nằm trên Drive, và id cần ghi đè file cũ (lời đã được thay)
    private val sync = context.getSharedPreferences("lyrics_sync", Context.MODE_PRIVATE)
    private fun ids(key: String) = sync.getStringSet(key, emptySet()).orEmpty()
    private fun setIds(key: String, value: Set<String>) = sync.edit().putStringSet(key, value).apply()

    /** Lời mới chỉ lưu trên máy. */
    fun pending(): List<String> = (_saved.value.keys - ids("uploaded")).toList()
    fun needsOverwrite(trackId: String) = trackId in ids("overwrite")
    fun markUploaded(trackId: String) {
        setIds("uploaded", ids("uploaded") + trackId)
        setIds("overwrite", ids("overwrite") - trackId)
    }

    fun put(trackId: String, lyrics: String, replacing: Boolean = false) {
        setIds("uploaded", ids("uploaded") - trackId)
        if (replacing) setIds("overwrite", ids("overwrite") + trackId)
        lyricsPrefs.edit().putString(trackId, lyrics).apply()
        _saved.value = _saved.value + (trackId to lyrics)
    }
}
