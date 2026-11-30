package com.vidsave.downloader.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vidsave.downloader.data.DownloadRepository
import com.vidsave.downloader.data.local.DownloadEntity
import com.vidsave.downloader.data.local.SettingsRepository
import com.vidsave.downloader.data.local.UserSettings
import com.vidsave.downloader.data.network.MediaResolver
import com.vidsave.downloader.domain.AppError
import com.vidsave.downloader.domain.AppThemeMode
import com.vidsave.downloader.domain.LibrarySortOrder
import com.vidsave.downloader.domain.MediaFormat
import com.vidsave.downloader.domain.MediaStreamOption
import com.vidsave.downloader.domain.Platform
import com.vidsave.downloader.domain.ResolveResult
import com.vidsave.downloader.domain.ResolvedMedia
import com.vidsave.downloader.domain.UrlValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val urlInput: String = "",
    val detectedPlatform: Platform? = null,
    val isResolving: Boolean = false,
    val resolvedMedia: ResolvedMedia? = null,
    val selectedStreamId: String? = null,
    val error: AppError? = null,
    val statusBanner: String? = null
)

class MainViewModel(
    private val downloadRepository: DownloadRepository,
    private val settingsRepository: SettingsRepository,
    private val mediaResolver: MediaResolver
) : ViewModel() {

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _librarySearch = MutableStateFlow("")
    val librarySearch: StateFlow<String> = _librarySearch.asStateFlow()

    private val _librarySort = MutableStateFlow(LibrarySortOrder.DATE_DESC)
    val librarySort: StateFlow<LibrarySortOrder> = _librarySort.asStateFlow()

    private val _playingEntity = MutableStateFlow<DownloadEntity?>(null)
    val playingEntity: StateFlow<DownloadEntity?> = _playingEntity.asStateFlow()

    val settings: StateFlow<UserSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val activeDownloads: StateFlow<List<DownloadEntity>> = downloadRepository.observeActiveDownloads()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val libraryDownloads: StateFlow<List<DownloadEntity>> = combine(
        downloadRepository.observeCompletedDownloads(),
        _librarySearch,
        _librarySort
    ) { items, query, sortOrder ->
        val filtered = if (query.isBlank()) {
            items
        } else {
            val q = query.trim().lowercase()
            items.filter {
                it.title.lowercase().contains(q) ||
                    it.platformEnum().displayName.lowercase().contains(q) ||
                    it.resolutionLabel.lowercase().contains(q)
            }
        }
        when (sortOrder) {
            LibrarySortOrder.DATE_DESC -> filtered.sortedByDescending { it.createdAt }
            LibrarySortOrder.SIZE_DESC -> filtered.sortedByDescending { it.totalBytes }
            LibrarySortOrder.PLATFORM -> filtered.sortedBy { it.platformEnum().displayName }
            LibrarySortOrder.DURATION_DESC -> filtered.sortedByDescending { it.durationMs }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onUrlChanged(newUrl: String) {
        val detected = UrlValidator.validate(newUrl).getOrNull()?.let { UrlValidator.detectPlatform(it) }
        _homeState.update {
            it.copy(
                urlInput = newUrl,
                detectedPlatform = detected,
                error = null,
                statusBanner = null
            )
        }
    }

    fun onSharedTextReceived(sharedText: String?) {
        val extracted = UrlValidator.extractUrlFromSharedText(sharedText) ?: return
        onUrlChanged(extracted)
        analyzeCurrentUrl()
    }

    fun clearUrl() {
        _homeState.value = HomeUiState()
    }

    fun analyzeCurrentUrl() {
        val url = _homeState.value.urlInput.trim()
        if (url.isBlank()) {
            _homeState.update { it.copy(error = AppError.InvalidUrl("Paste or enter a video URL first.")) }
            return
        }

        viewModelScope.launch {
            _homeState.update {
                it.copy(isResolving = true, error = null, resolvedMedia = null, statusBanner = null)
            }
            when (val result = mediaResolver.resolve(url)) {
                is ResolveResult.Success -> {
                    _homeState.update {
                        it.copy(
                            isResolving = false,
                            detectedPlatform = result.media.platform,
                            resolvedMedia = result.media,
                            selectedStreamId = result.media.streams.firstOrNull()?.id,
                            error = null
                        )
                    }
                }
                is ResolveResult.Failure -> {
                    _homeState.update {
                        it.copy(
                            isResolving = false,
                            resolvedMedia = null,
                            error = result.error
                        )
                    }
                }
            }
        }
    }

    fun selectStream(streamId: String) {
        _homeState.update { it.copy(selectedStreamId = streamId) }
    }

    fun startSelectedDownload() {
        val state = _homeState.value
        val media = state.resolvedMedia ?: return
        val option: MediaStreamOption = media.streams.firstOrNull { it.id == state.selectedStreamId }
            ?: media.streams.firstOrNull()
            ?: return

        viewModelScope.launch {
            downloadRepository.enqueueDownload(
                media = media,
                option = option,
                wifiOnly = settings.value.wifiOnly
            )
            _homeState.update {
                it.copy(
                    statusBanner = "Added "${media.title}" (${option.resolutionLabel}) to Active Downloads."
                )
            }
        }
    }

    fun pauseDownload(entity: DownloadEntity) {
        viewModelScope.launch { downloadRepository.pauseDownload(entity) }
    }

    fun resumeOrRetryDownload(entity: DownloadEntity) {
        viewModelScope.launch { downloadRepository.resumeOrRetryDownload(entity, settings.value.wifiOnly) }
    }

    fun cancelDownload(entity: DownloadEntity) {
        viewModelScope.launch { downloadRepository.cancelDownload(entity) }
    }

    fun clearFailedDownloads() {
        viewModelScope.launch { downloadRepository.clearFailed() }
    }

    fun updateLibrarySearch(query: String) {
        _librarySearch.value = query
    }

    fun updateLibrarySort(order: LibrarySortOrder) {
        _librarySort.value = order
    }

    fun renameCompleted(entity: DownloadEntity, newTitle: String) {
        viewModelScope.launch { downloadRepository.renameCompleted(entity, newTitle) }
    }

    fun deleteCompleted(entity: DownloadEntity) {
        viewModelScope.launch { downloadRepository.deleteCompleted(entity) }
    }

    fun openPlayer(entity: DownloadEntity) {
        _playingEntity.value = entity
    }

    fun closePlayer() {
        _playingEntity.value = null
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setWifiOnly(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setWifiOnly(enabled) }
    }

    fun setMaxConcurrent(count: Int) {
        viewModelScope.launch { settingsRepository.setMaxConcurrentDownloads(count) }
    }

    fun setPreferredAudio(format: MediaFormat) {
        viewModelScope.launch { settingsRepository.setPreferredAudioFormat(format) }
    }

    class Factory(
        private val downloadRepository: DownloadRepository,
        private val settingsRepository: SettingsRepository,
        private val mediaResolver: MediaResolver
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(downloadRepository, settingsRepository, mediaResolver) as T
        }
    }
}
