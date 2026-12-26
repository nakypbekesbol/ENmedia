package com.enmedia.app.engine

enum class MediaMode(val labelRu: String) {
    VIDEO("Видео"),
    AUDIO("Аудио"),
    PHOTO("Фото")
}

data class RealFormatOption(
    val id: String,
    val mode: MediaMode,
    val label: String,
    val formatSelector: String,
    val ext: String,
    val codec: String,
    val sizeBytes: Long,
    val height: Int = 0,
    val abrKbps: Double = 0.0,
    val needsMerge: Boolean = false
) {
    val sizeFormatted: String
        get() = formatBytes(sizeBytes)
}

data class ProbedMedia(
    val url: String,
    val title: String,
    val uploader: String,
    val platform: String,
    val durationFormatted: String,
    val thumbnailUrl: String?,
    val videoOptions: List<RealFormatOption>,
    val audioOptions: List<RealFormatOption>,
    val photoOptions: List<RealFormatOption>
) {
    val availableModes: List<MediaMode>
        get() = buildList {
            if (videoOptions.isNotEmpty()) add(MediaMode.VIDEO)
            if (audioOptions.isNotEmpty()) add(MediaMode.AUDIO)
            if (photoOptions.isNotEmpty()) add(MediaMode.PHOTO)
        }
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELED
}

data class DownloadTask(
    val id: String,
    val url: String,
    val title: String,
    val platform: String,
    val mode: MediaMode,
    val option: RealFormatOption,
    val thumbnailUrl: String?,
    val progress: Int = 0,
    val statusText: String = "Ожидание...",
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val outputPath: String? = null
)

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "Размер авто"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format("%.2f ГБ", gb)
        mb >= 1.0 -> String.format("%.1f МБ", mb)
        else -> String.format("%.0f КБ", kb)
    }
}

fun formatDuration(seconds: Long): String {
    if (seconds <= 0L) return "Live / Авто"
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
    else String.format("%02d:%02d", m, s)
}
