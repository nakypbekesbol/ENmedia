package com.enmedia.app.engine

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object YtDlpEngine {

    private fun outputDir(): File {
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "ENmedia"
        )
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun probeUrl(url: String, cookiesFile: File? = null): Result<ProbedMedia> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = YoutubeDLRequest(url.trim()).apply {
                    addOption("--dump-single-json")
                    addOption("--no-warnings")
                    addOption("--no-playlist")
                    if (cookiesFile != null && cookiesFile.exists()) {
                        addOption("--cookies", cookiesFile.absolutePath)
                    }
                }
                val response = YoutubeDL.getInstance().execute(request, null, null)
                val json = response.out.trim()
                if (json.isBlank()) error("Сервер не вернул данные о форматах")
                FormatParser.parse(json, url.trim())
            }
        }

    suspend fun download(
        context: Context,
        task: DownloadTask,
        sponsorBlock: Boolean,
        embedSubtitles: Boolean,
        cookiesFile: File? = null,
        onProgress: (percent: Int, statusText: String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = outputDir()
            val beforeFiles = dir.listFiles()?.map { it.absolutePath }?.toSet() ?: emptySet()
            val startedAt = System.currentTimeMillis()

            val request = YoutubeDLRequest(task.url).apply {
                addOption("-f", task.option.formatSelector)
                addOption("--no-playlist")
                addOption("--no-mtime")
                addOption("--print", "after_move:filepath")
                addOption("-o", "${dir.absolutePath}/%(title).120B [%(id)s].%(ext)s")

                // Сохраняем реальный контейнер без лишней перекодировки
                if (task.option.mode == MediaMode.VIDEO && task.option.needsMerge) {
                    val mergeExt = when (task.option.ext.lowercase()) {
                        "webm", "mkv", "ogv" -> "mkv"
                        else -> "mp4"
                    }
                    addOption("--merge-output-format", mergeExt)
                }

                if (task.option.mode == MediaMode.VIDEO && embedSubtitles) {
                    addOption("--embed-subs")
                    addOption("--sub-langs", "ru,en")
                }

                if (task.option.mode == MediaMode.VIDEO && sponsorBlock) {
                    addOption("--sponsorblock-remove", "sponsor,selfpromo")
                }

                if (cookiesFile != null && cookiesFile.exists()) {
                    addOption("--cookies", cookiesFile.absolutePath)
                }
            }

            val response = YoutubeDL.getInstance().execute(request, task.id) { progress, etaInSeconds, line ->
                val pct = progress.toInt().coerceIn(0, 100)
                val eta = if (etaInSeconds > 0) " · ${etaInSeconds} с" else ""
                val text = if (pct > 0) "$pct%$eta" else line.take(42).ifBlank { "Загрузка..." }
                onProgress(pct, text)
            }

            val printedFile = response.out
                .lineSequence()
                .map { it.trim() }
                .lastOrNull { it.startsWith("/") && File(it).isFile }

            val actualFile = printedFile?.let(::File)
                ?: dir.listFiles()
                    ?.filter { it.isFile && (it.absolutePath !in beforeFiles || it.lastModified() >= startedAt - 2000L) }
                    ?.maxByOrNull { it.lastModified() }

            if (actualFile != null) {
                MediaScannerConnection.scanFile(context, arrayOf(actualFile.absolutePath), null, null)
                actualFile.absolutePath
            } else {
                MediaScannerConnection.scanFile(context, arrayOf(dir.absolutePath), null, null)
                dir.absolutePath
            }
        }
    }

    fun cancel(taskId: String) {
        runCatching {
            YoutubeDL.getInstance().destroyProcessById(taskId)
        }
    }

    suspend fun updateEngine(context: Context): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val status = YoutubeDL.getInstance().updateYoutubeDL(
                context,
                YoutubeDL.UpdateChannel.STABLE
            )
            when (status) {
                YoutubeDL.UpdateStatus.DONE -> "yt-dlp обновлён"
                YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "Актуальная версия"
                else -> "Проверка завершена"
            }
        }
    }
}
