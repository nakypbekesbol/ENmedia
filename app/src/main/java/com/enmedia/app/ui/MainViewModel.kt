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

data class MainUiState(
    val tab: AppTab = AppTab.HOME,
    val urlInput: String = "",
    val isProbing: Boolean = false,
    val probeError: String? = null,
    val probedMedia: ProbedMedia? = null,
    val selectedMode: MediaMode? = null,
    val selectedOption: RealFormatOption? = null,
    val activeDownloads: List<DownloadTask> = emptyList(),
    val history: List<DownloadTask> = emptyList(),
    val historyFilter: MediaMode? = null,
    val sponsorBlock: Boolean = true,
    val embedSubtitles: Boolean = false,
    val cookiesImported: Boolean = false,
    val engineStatusText: String = "yt-dlp готов",
    val isUpdatingEngine: Boolean = false,
    val toastMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState

    private val cookiesFile: File
        get() = File(getApplication<Application>().filesDir, "cookies.txt")

    init {
        _uiState.update { it.copy(cookiesImported = cookiesFile.exists()) }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(tab = tab) }
    }

    fun updateUrl(url: String) {
        _uiState.update { it.copy(urlInput = url, probeError = null) }
    }

    fun clearUrl() {
        _uiState.update {
            it.copy(
                urlInput = "",
                probeError = null,
                probedMedia = null,
                selectedMode = null,
                selectedOption = null
            )
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun handleIncomingShare(sharedText: String) {
        val extracted = Regex("https?://\\S+").find(sharedText)?.value ?: return
        _uiState.update { it.copy(urlInput = extracted, tab = AppTab.HOME) }
        probeCurrentUrl(extracted)
    }

    fun probeCurrentUrl(overrideUrl: String? = null) {
        val target = (overrideUrl ?: _uiState.value.urlInput).trim()
        if (!target.startsWith("http://") && !target.startsWith("https://")) {
            _uiState.update { it.copy(probeError = "Введите корректную ссылку (https://...)") }
            return
        }

        _uiState.update {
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
                    _uiState.update {
                        it.copy(
                            isProbing = false,
                            probeError = "Доступные форматы со звуком или фото не найдены"
                        )
                    }
                    return@onSuccess
                }
                val initialMode = modes.first()
                val options = optionsForMode(media, initialMode)
                _uiState.update {
                    it.copy(
                        isProbing = false,
                        probedMedia = media,
                        selectedMode = initialMode,
                        selectedOption = options.firstOrNull()
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isProbing = false,
                        probeError = err.message?.take(220) ?: "Не удалось получить форматы"
                    )
                }
            }
        }
    }

    fun selectMode(mode: MediaMode) {
        val media = _uiState.value.probedMedia ?: return
        val options = optionsForMode(media, mode)
        if (options.isEmpty()) return
        _uiState.update {
            it.copy(
                selectedMode = mode,
                selectedOption = options.firstOrNull()
            )
        }
    }

    fun selectOption(option: RealFormatOption) {
        _uiState.update { it.copy(selectedOption = option) }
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
