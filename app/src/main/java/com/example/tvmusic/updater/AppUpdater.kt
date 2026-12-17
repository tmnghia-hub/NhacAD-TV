package com.example.tvmusic.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.tvmusic.BuildConfig
import com.example.tvmusic.data.remote.api.GitHubReleaseApi
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val currentVersion: String) : UpdateUiState
    data class Available(
        val versionName: String,
        val apkUrl: String,
        val sizeBytes: Long,
        val releaseNotes: String
    ) : UpdateUiState
    data class Downloading(val versionName: String, val progressPercent: Int) : UpdateUiState
    data class PermissionRequired(val apkFile: File, val versionName: String) : UpdateUiState
    data class ReadyToInstall(val apkFile: File, val versionName: String) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

@Singleton
class AppUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val releaseApi: GitHubReleaseApi,
    private val okHttpClient: OkHttpClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private var downloadJob: Job? = null

    fun checkForUpdate(silent: Boolean = false) {
        val repoSlug = BuildConfig.GITHUB_REPO.trim()
        val parts = repoSlug.split("/")
        if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            if (!silent) {
                _updateState.value = UpdateUiState.Error("Bản cài đặt hiện tại chưa gắn thông tin GitHub Repo.")
            }
            return
        }

        val currentState = _updateState.value
        if (currentState is UpdateUiState.Downloading || currentState is UpdateUiState.Checking) return

        scope.launch {
            if (!silent) _updateState.value = UpdateUiState.Checking
            try {
                val release = withContext(Dispatchers.IO) {
                    releaseApi.getLatestRelease(owner = parts[0], repo = parts[1])
                }
                if (release.draft) {
                    if (!silent) _updateState.value = UpdateUiState.UpToDate("v${BuildConfig.VERSION_NAME}")
                    return@launch
                }

                val remoteVersionCode = parseVersionCodeFromTag(release.tagName)
                val apkAsset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }

                if (remoteVersionCode != null && remoteVersionCode > BuildConfig.VERSION_CODE && apkAsset != null && apkAsset.browserDownloadUrl.isNotBlank()) {
                    _updateState.value = UpdateUiState.Available(
                        versionName = release.tagName.ifBlank { "v1.2.$remoteVersionCode" },
                        apkUrl = apkAsset.browserDownloadUrl,
                        sizeBytes = apkAsset.size,
                        releaseNotes = release.body.trim()
                    )
                } else {
                    if (!silent) _updateState.value = UpdateUiState.UpToDate("v${BuildConfig.VERSION_NAME}")
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (!silent) {
                    _updateState.value = UpdateUiState.Error("Không kiểm tra được cập nhật: ${t.localizedMessage ?: "Lỗi mạng"}")
                }
            }
        }
    }

    fun downloadAndInstall(versionName: String, apkUrl: String) {
        if (downloadJob?.isActive == true) return

        downloadJob = scope.launch {
            _updateState.value = UpdateUiState.Downloading(versionName, 0)
            try {
                val apkFile = withContext(Dispatchers.IO) {
                    val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                    val targetFile = File(updatesDir, "tvmusic-update.apk")
                    val tempFile = File(updatesDir, "tvmusic-update.apk.part")

                    val request = Request.Builder().url(apkUrl).build()
                    okHttpClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IllegalStateException("Máy chủ trả về mã ${response.code}")
                        }
                        val body = response.body ?: throw IllegalStateException("Dữ liệu tải trống")
                        val totalBytes = body.contentLength()
                        var downloaded = 0L
                        var lastReported = -1

                        body.byteStream().use { input ->
                            FileOutputStream(tempFile).use { output ->
                                val buffer = ByteArray(16 * 1024)
                                while (true) {
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    output.write(buffer, 0, read)
                                    downloaded += read
                                    if (totalBytes > 0L) {
                                        val percent = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                        if (percent != lastReported) {
                                            lastReported = percent
                                            _updateState.value = UpdateUiState.Downloading(versionName, percent)
                                        }
                                    }
                                }
                                output.flush()
                            }
                        }
                    }

                    if (targetFile.exists()) targetFile.delete()
                    if (!tempFile.renameTo(targetFile)) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                    }
                    targetFile
                }

                launchInstall(apkFile, versionName)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _updateState.value = UpdateUiState.Error("Tải bản cập nhật thất bại: ${t.localizedMessage ?: "Lỗi kết nối"}")
            }
        }
    }

    fun launchInstall(apkFile: File, versionName: String) {
        if (!apkFile.exists()) {
            _updateState.value = UpdateUiState.Error("Không tìm thấy file cài đặt. Vui lòng tải lại.")
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            _updateState.value = UpdateUiState.PermissionRequired(apkFile, versionName)
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(permIntent) }
            return
        }

        _updateState.value = UpdateUiState.ReadyToInstall(apkFile, versionName)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(installIntent) }.onFailure { err ->
            _updateState.value = UpdateUiState.Error("Không mở được trình cài đặt: ${err.localizedMessage}")
        }
    }

    fun dismissUpdateBanner() {
        _updateState.value = UpdateUiState.Idle
    }

    private fun parseVersionCodeFromTag(tag: String): Int? {
        val cleaned = tag.trim().removePrefix("v").removePrefix("V")
        return cleaned.substringAfterLast('.').toIntOrNull()
    }
}
