package com.example.tvmusic

import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import android.Manifest
import android.app.UiModeManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.tvmusic.domain.repository.MusicRepository
import com.example.tvmusic.player.PlaybackConnection
import com.example.tvmusic.ui.mobile.MobileMusicApp
import com.example.tvmusic.ui.mobile.theme.MobileMusicTheme
import com.example.tvmusic.ui.navigation.TvMusicApp
import com.example.tvmusic.ui.theme.TvMusicTheme
import com.example.tvmusic.updater.AppUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var playbackConnection: PlaybackConnection
    @Inject lateinit var listeningStats: com.example.tvmusic.player.ListeningStats
    @Inject lateinit var resumeManager: com.example.tvmusic.player.ResumeManager
    @Inject lateinit var musicRepository: MusicRepository
    @Inject lateinit var appUpdater: AppUpdater

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Đăng ký trước setContent nên chỉ chạy khi điều hướng không còn màn nào để lùi: thoát app và tắt nhạc
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                playbackConnection.pause()
                finish()
            }
        })
        val isTv = isAndroidTvDevice()
        requestedOrientation = if (isTv) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            enableEdgeToEdge()
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }

        requestNotificationPermissionIfNeeded()
        playbackConnection.connect()
        appUpdater.checkForUpdate(silent = true)

        setContent {
            if (isTv) {
                TvMusicTheme {
                    androidx.compose.foundation.layout.Box {
                        TvMusicApp(playbackConnection = playbackConnection)
                        com.example.tvmusic.ui.components.ResumeCard(
                            manager = resumeManager, focusOnShow = true,
                            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                                .navigationBarsPadding().padding(bottom = 24.dp)
                        )
                    }
                }
            } else {
                MobileMusicTheme {
                    androidx.compose.foundation.layout.Box {
                        MobileMusicApp(playbackConnection = playbackConnection)
                        com.example.tvmusic.ui.components.ResumeCard(
                            manager = resumeManager, focusOnShow = false,
                            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                                .navigationBarsPadding().padding(bottom = 92.dp)
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            musicRepository.syncDriveIfDue(force = false)
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (event?.repeatCount == 0 && playbackConnection.handleMediaKeyEvent(keyCode)) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun isAndroidTvDevice(): Boolean {
        val uiModeManager = getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        if (uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION) {
            return true
        }
        return packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) &&
            !packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
