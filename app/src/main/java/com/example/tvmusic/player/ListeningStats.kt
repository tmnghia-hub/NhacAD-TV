package com.example.tvmusic.player

import com.example.tvmusic.data.local.PlaylistStore
import com.example.tvmusic.domain.repository.MusicRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

/** Đếm một lượt nghe khi bài đã phát qua 30 giây, và ghi nhận bài mới sau mỗi lần quét. */
@OptIn(kotlinx.coroutines.FlowPreview::class)
@Singleton
class ListeningStats @Inject constructor(
    store: PlaylistStore,
    connection: PlaybackConnection,
    repository: MusicRepository
) {
    init {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope.launch {
            var counted: String? = null
            combine(connection.playbackState, connection.progress) { s, p -> s.currentTrack?.id to p.positionMs }
                .collect { (id, position) ->
                    if (id == null) return@collect
                    if (position < 5_000L && counted == id) counted = null // phát lại từ đầu
                    if (position >= 30_000L && counted != id) {
                        counted = id
                        store.countPlay(id)
                    }
                }
        }
        scope.launch {
            // Chờ quét xong hẳn (yên 20 giây) để lần quét đầu không bị coi là "mới thêm"
            repository.observeDriveTracks().debounce(20_000L).collect { tracks -> store.noteTracks(tracks.map { it.id }) }
        }
    }
}
