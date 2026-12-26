package com.enmedia.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.enmedia.app.engine.DownloadStatus
import com.enmedia.app.engine.DownloadTask
import com.enmedia.app.engine.MediaMode
import com.enmedia.app.engine.ProbedMedia
import com.enmedia.app.engine.RealFormatOption
import com.enmedia.app.engine.YtDlpEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class AppTab(val labelRu: String) {
    HOME("Загрузка"),
    QUEUE("Очередь"),
    SETTINGS("Настройки")
}

data class PlatformTabState(
    val urlInput: String = "",
    val isProbing: Boolean = false,
    val probeError: String? = null,
    val probedMedia: ProbedMedia? = null,
    val selectedMode: MediaMode? = null,
    val selectedOption: RealFormatOption? = null
)

data class MainUiState(
    val tab: AppTab = AppTab.HOME,
    val selectedPlatform: PlatformItem = PlatformItem.YOUTUBE,
    val platformStates: Map<PlatformItem, PlatformTabState> = emptyMap(),
    val activeDownloads: List<DownloadTask> = emptyList(),
    val history: List<DownloadTask> = emptyList(),
    val historyFilter: MediaMode? = null,
    val sponsorBlock: Boolean = true,
    val embedSubtitles: Boolean = false,
    val cookiesImported: Boolean = false,
    val engineStatusText: String = "yt-dlp готов",
    val isUpdatingEngine: Boolean = false,
    val toastMessage: String? = null
) {
    private val current: PlatformTabState
        get() = platformStates[selectedPlatform] ?: PlatformTabState()

    val urlInput: String get() = current.urlInput
    val isProbing: Boolean get() = current.isProbing
    val probeError: String? get() = current.probeError
    val probedMedia: ProbedMedia? get() = current.probedMedia
    val selectedMode: MediaMode? get() = current.selectedMode
    val selectedOption: RealFormatOption? get() = current.selectedOption
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState

    private val cookiesFile: File
        get() = File(getApplication<Application>().filesDir, "cookies.txt")

    init {
        _uiState.update { it.copy(cookiesImported = cookiesFile.exists()) }
    }

    private fun updatePlatformState(
        platform: PlatformItem,
        transform: (PlatformTabState) -> PlatformTabState
    ) {
        _uiState.update { state ->
            val old = state.platformStates[platform] ?: PlatformTabState()
            val updated = state.platformStates.toMutableMap().apply {
                put(platform, transform(old))
            }
            state.copy(platformStates = updated)
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(tab = tab) }
    }

    fun selectPlatform(platform: PlatformItem) {
        _uiState.update { it.copy(selectedPlatform = platform) }
    }

    fun updateUrl(url: String) {
        val currentPlatform = _uiState.value.selectedPlatform
        updatePlatformState(currentPlatform) {
            it.copy(urlInput = url, probeError = null)
        }
    }

    fun clearUrl() {
        val currentPlatform = _uiState.value.selectedPlatform
        updatePlatformState(currentPlatform) { PlatformTabState() }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun handleIncomingShare(sharedText: String) {
        val extracted = Regex("https?://\\S+").find(sharedText)?.value ?: return
        val matched = detectPlatformFromUrl(extracted)
        if (matched != null) {
            _uiState.update { it.copy(selectedPlatform = matched, tab = AppTab.HOME) }
            updatePlatformState(matched) {
                it.copy(urlInput = extracted, probeError = null)
            }
            probeCurrentUrl(overrideUrl = extracted, targetPlatform = matched)
        } else {
            val current = _uiState.value.selectedPlatform
            _uiState.update { it.copy(tab = AppTab.HOME) }
            updatePlatformState(current) {
                it.copy(urlInput = extracted, probeError = null)
            }
            probeCurrentUrl(overrideUrl = extracted, targetPlatform = current)
        }
    }

    fun probeCurrentUrl(
        overrideUrl: String? = null,
        targetPlatform: PlatformItem = _uiState.value.selectedPlatform
    ) {
        val currentTabState = _uiState.value.platformStates[targetPlatform] ?: PlatformTabState()
        val target = (overrideUrl ?: currentTabState.urlInput).trim()

        if (!target.startsWith("http://") && !target.startsWith("https://")) {
            updatePlatformState(targetPlatform) {
                it.copy(probeError = "Введите корректную ссылку (https://...)")
            }
            return
        }

        // Жёсткая проверка: вкладка каждой платформы принимает ТОЛЬКО свои ссылки!
        val detected = detectPlatformFromUrl(target)
        if (detected != null && detected != targetPlatform) {
            updatePlatformState(targetPlatform) {
                it.copy(
                    isProbing = false,
                    probedMedia = null,
                    selectedMode = null,
                    selectedOption = null,
                    probeError = "Эта ссылка относится к ${detected.label}, а не к ${targetPlatform.label}."
                )
            }
            return
        }

        updatePlatformState(targetPlatform) {
            it.copy(
                isProbing = true,
                probeError = null,
                probedMedia = null,
                selectedMode = null,
                selectedOption = null
            )
        }

        viewModelScope.launch {
            val result = YtDlpEngine.probeUrl(
                url = target,
                cookiesFile = cookiesFile.takeIf { it.exists() }
            )
            result.onSuccess { media ->
                val modes = media.availableModes
                if (modes.isEmpty()) {
                    updatePlatformState(targetPlatform) {
                        it.copy(
                            isProbing = false,
                            probeError = "Доступные форматы со звуком или фото не найдены"
                        )
                    }
                    return@onSuccess
                }
                val initialMode = modes.first()
                val options = optionsForMode(media, initialMode)
                updatePlatformState(targetPlatform) {
                    it.copy(
                        isProbing = false,
                        probedMedia = media,
                        selectedMode = initialMode,
                        selectedOption = options.firstOrNull()
                    )
                }
            }.onFailure { err ->
                updatePlatformState(targetPlatform) {
                    it.copy(
                        isProbing = false,
                        probeError = err.message?.take(220) ?: "Не удалось получить форматы"
                    )
                }
            }
        }
    }

    fun selectMode(mode: MediaMode) {
        val platform = _uiState.value.selectedPlatform
        val media = _uiState.value.platformStates[platform]?.probedMedia ?: return
        val options = optionsForMode(media, mode)
        if (options.isEmpty()) return
        updatePlatformState(platform) {
            it.copy(selectedMode = mode, selectedOption = options.firstOrNull())
        }
    }

    fun selectOption(option: RealFormatOption) {
        val platform = _uiState.value.selectedPlatform
        updatePlatformState(platform) {
            it.copy(selectedOption = option)
        }
    }

    fun startDownload() {
        val state = _uiState.value
        val media = state.probedMedia ?: return
        val option = state.selectedOption ?: return

        val task = DownloadTask(
            id = "dl_${UUID.randomUUID().toString().take(8)}",
            url = media.url,
            title = media.title,
            platform = media.platform,
            mode = option.mode,
            option = option,
            thumbnailUrl = media.thumbnailUrl,
            progress = 0,
            statusText = "Подготовка...",
            status = DownloadStatus.DOWNLOADING
        )

        _uiState.update {
            it.copy(
                activeDownloads = listOf(task) + it.activeDownloads,
                tab = AppTab.QUEUE,
                toastMessage = "Добавлено: ${option.label}"
            )
        }

        viewModelScope.launch {
            val result = YtDlpEngine.download(
                context = getApplication(),
                task = task,
                sponsorBlock = state.sponsorBlock,
                embedSubtitles = state.embedSubtitles,
                cookiesFile = cookiesFile.takeIf { it.exists() },
                onProgress = { pct, statusText ->
                    _uiState.update { current ->
                        current.copy(
                            activeDownloads = current.activeDownloads.map { item ->
                                if (item.id == task.id) {
                                    item.copy(progress = pct, statusText = statusText)
                                } else item
                            }
                        )
                    }
                }
            )

            result.onSuccess { outDir ->
                _uiState.update { current ->
                    val finished = current.activeDownloads.find { it.id == task.id }
                        ?.copy(
                            progress = 100,
                            status = DownloadStatus.COMPLETED,
                            statusText = "Сохранено",
                            outputPath = outDir
                        )
                    current.copy(
                        activeDownloads = current.activeDownloads.filterNot { it.id == task.id },
                        history = if (finished != null) listOf(finished) + current.history else current.history,
                        toastMessage = "Готово: ${option.label}"
                    )
                }
            }.onFailure { err ->
                _uiState.update { current ->
                    val failed = current.activeDownloads.find { it.id == task.id }
                        ?.copy(
                            status = DownloadStatus.FAILED,
                            statusText = err.message?.take(60) ?: "Ошибка загрузки"
                        )
                    current.copy(
                        activeDownloads = current.activeDownloads.filterNot { it.id == task.id },
                        history = if (failed != null) listOf(failed) + current.history else current.history,
                        toastMessage = "Ошибка: ${err.message?.take(80) ?: "не удалось скачать"}"
                    )
                }
            }
        }
    }

    fun cancelDownload(taskId: String) {
        YtDlpEngine.cancel(taskId)
        _uiState.update { current ->
            current.copy(
                activeDownloads = current.activeDownloads.filterNot { it.id == taskId },
                toastMessage = "Загрузка отменена"
            )
        }
    }

    fun setHistoryFilter(mode: MediaMode?) {
        _uiState.update { it.copy(historyFilter = mode) }
    }

    fun deleteHistoryItem(taskId: String) {
        _uiState.update { current ->
            current.copy(history = current.history.filterNot { it.id == taskId })
        }
    }

    fun toggleSponsorBlock() {
        _uiState.update { it.copy(sponsorBlock = !it.sponsorBlock) }
    }

    fun toggleEmbedSubtitles() {
        _uiState.update { it.copy(embedSubtitles = !it.embedSubtitles) }
    }

    fun importCookies(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val input = getApplication<Application>().contentResolver.openInputStream(uri)
                    ?: error("Не удалось открыть файл")
                input.use { stream ->
                    cookiesFile.outputStream().use { out ->
                        stream.copyTo(out)
                    }
                }
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        cookiesImported = true,
                        toastMessage = "Файл cookies.txt импортирован"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(toastMessage = "Ошибка импорта: ${err.message}")
                }
            }
        }
    }

    fun clearCookies() {
        if (cookiesFile.exists()) cookiesFile.delete()
        _uiState.update {
            it.copy(cookiesImported = false, toastMessage = "cookies.txt удалён")
        }
    }

    fun updateYtDlp() {
        if (_uiState.value.isUpdatingEngine) return
        _uiState.update { it.copy(isUpdatingEngine = true, engineStatusText = "Обновление...") }
        viewModelScope.launch {
            val result = YtDlpEngine.updateEngine(getApplication())
            result.onSuccess { msg ->
                _uiState.update {
                    it.copy(isUpdatingEngine = false, engineStatusText = msg, toastMessage = msg)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isUpdatingEngine = false,
                        engineStatusText = "Ошибка обновления",
                        toastMessage = err.message ?: "Не удалось обновить yt-dlp"
                    )
                }
            }
        }
    }

    private fun optionsForMode(media: ProbedMedia, mode: MediaMode): List<RealFormatOption> =
        when (mode) {
            MediaMode.VIDEO -> media.videoOptions
            MediaMode.AUDIO -> media.audioOptions
            MediaMode.PHOTO -> media.photoOptions
        }
}
