package com.example.tvmusic.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvmusic.domain.model.HomeSection
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import com.example.tvmusic.player.PlaybackConnection
import com.example.tvmusic.updater.AppUpdater
import com.example.tvmusic.updater.UpdateUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class HomeUiState(
    val allSections: List<HomeSection> = emptyList(),
    val selectedSectionId: String? = null,
    val isSyncing: Boolean = false,
    val autoSyncEnabled: Boolean = true,
    val lastSyncTimeMs: Long = 0L
) {
    val visibleSections: List<HomeSection>
        get() = if (selectedSectionId == null) allSections else allSections.filter { it.id == selectedSectionId }

    val featuredTrack: Track?
        get() = visibleSections.firstOrNull()?.tracks?.firstOrNull()
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val playbackConnection: PlaybackConnection,
    private val appUpdater: AppUpdater
) : ViewModel() {

    private val selectedSectionId = MutableStateFlow<String?>(null)
    private val isSyncing = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        musicRepository.observeHomeSections(forceRefresh = false),
        selectedSectionId,
        isSyncing,
        musicRepository.observeAutoSyncEnabled(),
        musicRepository.observeLastSyncTimeMs()
    ) { sections, selectedId, syncing, autoSync, lastSyncMs ->
        val validSelection = if (selectedId != null && sections.any { it.id == selectedId }) selectedId else null
        HomeUiState(
            allSections = sections,
            selectedSectionId = validSelection,
            isSyncing = syncing,
            autoSyncEnabled = autoSync,
            lastSyncTimeMs = lastSyncMs
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    val playbackState: StateFlow<PlaybackState> = playbackConnection.nowPlayingMeta
    val updateState: StateFlow<UpdateUiState> = appUpdater.updateState

    init {
        viewModelScope.launch {
            isSyncing.value = true
            musicRepository.syncDriveIfDue(force = false)
            isSyncing.value = false
        }
        viewModelScope.launch {
            while (isActive) {
                delay(30 * 60_000L)
                if (uiState.value.autoSyncEnabled) {
                    isSyncing.value = true
                    musicRepository.syncDriveIfDue(force = false)
                    isSyncing.value = false
                }
            }
        }
    }

    fun selectSectionFilter(sectionId: String?) { selectedSectionId.value = sectionId }

    fun syncNow() {
        viewModelScope.launch {
            isSyncing.value = true
            musicRepository.refreshGoogleDrive()
            isSyncing.value = false
        }
    }

    fun toggleAutoSync() {
        viewModelScope.launch {
            musicRepository.setAutoSyncEnabled(!uiState.value.autoSyncEnabled)
        }
    }

    fun playTrack(track: Track, queue: List<Track>) {
        playbackConnection.playTrack(track, queue)
        viewModelScope.launch { musicRepository.recordPlayHistory(track) }
    }

    fun checkForUpdate() = appUpdater.checkForUpdate(silent = false)
    fun downloadAndInstallUpdate(versionName: String, apkUrl: String) = appUpdater.downloadAndInstall(versionName, apkUrl)
    fun installReadyUpdate(apkFile: File, versionName: String) = appUpdater.launchInstall(apkFile, versionName)
    fun dismissUpdateBanner() = appUpdater.dismissUpdateBanner()
}
