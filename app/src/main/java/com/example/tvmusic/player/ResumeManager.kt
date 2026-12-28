package com.example.tvmusic.player

import android.content.Context
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class ResumeItem(val track: Track, val queue: List<Track>, val positionMs: Long)

/** Ghi nhớ bài đang nghe dở (hàng đợi + vị trí) để mở app là bấm nghe tiếp được. */
@Singleton
class ResumeManager @Inject constructor(
    @ApplicationContext context: Context,
    private val connection: PlaybackConnection,
    repository: MusicRepository
) {
    private data class Saved(val ids: List<String>, val currentId: String, val positionMs: Long)

    private val prefs = context.getSharedPreferences("resume", Context.MODE_PRIVATE)
    private val saved = MutableStateFlow(read())

    /** null khi chưa có gì để nghe tiếp hoặc đang có bài trong trình phát. */
    val pending: Flow<ResumeItem?> = combine(saved, repository.observeDriveTracks(), connection.playbackState) { s, tracks, state ->
        if (s == null || state.currentTrack != null) return@combine null
        val byId = tracks.associateBy { it.id }
        val queue = s.ids.mapNotNull { byId[it] }
        val track = byId[s.currentId] ?: return@combine null
        ResumeItem(track, queue.ifEmpty { listOf(track) }, s.positionMs)
    }

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).launch {
            combine(connection.playbackState, connection.progress) { state, progress -> state to progress }
                .collect { (state, progress) ->
                    val id = state.currentTrack?.id ?: return@collect
                    val last = saved.value
                    // Ghi khi đổi bài, khi tạm dừng, hoặc mỗi 5 giây
                    val changed = last?.currentId != id
                    if (changed || abs(progress.positionMs - last!!.positionMs) >= 5_000L ||
                        (!state.isPlaying && progress.positionMs > 0L && progress.positionMs != last.positionMs)
                    ) {
                        save(Saved(state.queue.map { it.id }.ifEmpty { listOf(id) }, id, progress.positionMs))
                    }
                }
        }
    }

    fun resume(item: ResumeItem) {
        connection.playQueue(item.queue, item.queue.indexOfFirst { it.id == item.track.id }.coerceAtLeast(0),
            // Mới nghe vài giây thì phát từ đầu: tua trong file FLAC trên Drive rất chậm
            if (item.positionMs < 15_000L) 0L else item.positionMs)
    }

    fun dismiss() {
        prefs.edit().clear().apply()
        saved.value = null
    }

    private fun save(value: Saved) {
        saved.value = value
        prefs.edit().putString("ids", value.ids.joinToString("\n"))
            .putString("current", value.currentId).putLong("position", value.positionMs).apply()
    }

    private fun read(): Saved? {
        val current = prefs.getString("current", null) ?: return null
        return Saved(prefs.getString("ids", "").orEmpty().split("\n"), current, prefs.getLong("position", 0L))
    }
}
