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

    fun setConfig(url: String, secret: String) {
        config.edit().putString("url", url.trim()).putString("secret", secret.trim()).apply()
    }

    fun put(trackId: String, lyrics: String) {
        lyricsPrefs.edit().putString(trackId, lyrics).apply()
        _saved.value = _saved.value + (trackId to lyrics)
    }
}
