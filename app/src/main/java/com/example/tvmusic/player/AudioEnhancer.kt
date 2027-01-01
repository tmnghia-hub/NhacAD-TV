package com.example.tvmusic.player

import android.content.Context
import android.media.audiofx.DynamicsProcessing
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import kotlin.math.pow

/** Tuỳ chọn âm thanh, đổi trong màn Hàng đợi và có hiệu lực ngay. */
object AudioPrefs {
    const val FADE = "fade"
    const val LEVEL = "level"
    fun of(context: Context) = context.getSharedPreferences("audio", Context.MODE_PRIVATE)
}

private val replayGainRegex = Regex("REPLAYGAIN_TRACK_GAIN[^0-9+-]*([+-]?\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE)

/**
 * Chuyển bài mờ dần và cân bằng âm lượng. Phát liền mạch (gapless) là sẵn có của ExoPlayer khi tắt mờ dần.
 * - Bài có thẻ ReplayGain: chỉnh âm lượng theo thẻ.
 * - Bài không có thẻ: dùng bộ nén của Android (từ Android 9) để kéo các bài về mức gần nhau.
 */
class AudioEnhancer(context: Context, private val player: ExoPlayer) : Player.Listener {
    private val prefs = AudioPrefs.of(context)
    private val handler = Handler(Looper.getMainLooper())
    private var tagGainDb: Float? = null
    private var compressor: DynamicsProcessing? = null
    private var compressorSession = 0

    private val tick = object : Runnable {
        override fun run() {
            apply()
            handler.postDelayed(this, if (player.isPlaying) 100L else 500L)
        }
    }

    init {
        player.addListener(this)
        handler.post(tick)
    }

    override fun onTracksChanged(tracks: Tracks) {
        tagGainDb = null
        for (group in tracks.groups) {
            if (group.type != C.TRACK_TYPE_AUDIO) continue
            val metadata = group.getTrackFormat(0).metadata ?: continue
            for (i in 0 until metadata.length()) {
                val match = replayGainRegex.find(metadata.get(i).toString()) ?: continue
                tagGainDb = match.groupValues[1].toFloatOrNull()
            }
        }
        apply()
    }

    private fun apply() {
        val level = prefs.getBoolean(AudioPrefs.LEVEL, true)
        val gainDb = tagGainDb
        setCompressor(level && gainDb == null)

        // Âm lượng bằng 0 nghĩa là người dùng đang tắt tiếng: giữ nguyên
        if (player.volume == 0f) return
        var volume = if (level && gainDb != null) 10f.pow(gainDb / 20f).coerceAtMost(1f) else 1f
        if (prefs.getBoolean(AudioPrefs.FADE, true)) {
            val position = player.currentPosition
            val duration = player.duration
            if (position < 1_500L) volume *= (position / 1_500f).coerceIn(0.05f, 1f)
            if (duration != C.TIME_UNSET && player.hasNextMediaItem() && duration - position < 3_000L) {
                volume *= ((duration - position) / 3_000f).coerceIn(0.05f, 1f)
            }
        }
        volume = volume.coerceIn(0.01f, 1f)
        if (player.volume != volume) player.volume = volume
    }

    private fun setCompressor(wanted: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val session = player.audioSessionId
        if (session != compressorSession) {
            compressor?.release()
            compressor = null
            compressorSession = session
        }
        if (compressor == null && wanted && session != C.AUDIO_SESSION_ID_UNSET) {
            compressor = runCatching { createCompressor(session) }.getOrNull()
        }
        // setEnabled trả về mã lỗi nên phải gọi trực tiếp, không gán như thuộc tính
        runCatching { compressor?.let { if (it.enabled != wanted) it.setEnabled(wanted) } }
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.P)
    private fun createCompressor(session: Int): DynamicsProcessing {
        val config = DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION, 2,
            false, 0, true, 1, false, 0, true
        ).build()
        return DynamicsProcessing(0, session, config).apply {
            // Nén nhẹ một dải: bài to hạ bớt, sau đó nâng đều 3 dB; bộ giới hạn chống vỡ tiếng
            setMbcBandAllChannelsTo(0, DynamicsProcessing.MbcBand(true, 20_000f, 50f, 300f, 2.5f, -20f, 6f, -90f, 1f, 0f, 3f))
            setLimiterAllChannelsTo(DynamicsProcessing.Limiter(true, true, 0, 1f, 60f, 10f, -1f, 0f))
        }
    }

    fun release() {
        handler.removeCallbacks(tick)
        player.removeListener(this)
        compressor?.release()
        compressor = null
    }
}
