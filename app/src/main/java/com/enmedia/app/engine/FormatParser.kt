package com.enmedia.app.engine

import org.json.JSONArray
import org.json.JSONObject

object FormatParser {

    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif")

    fun parse(rawJson: String, fallbackUrl: String): ProbedMedia {
        val root = JSONObject(rawJson)
        val url = root.optString("webpage_url").ifBlank { fallbackUrl }
        val title = root.optString("title").ifBlank { "Без названия" }
        val uploader = root.optString("uploader")
            .ifBlank { root.optString("channel") }
            .ifBlank { root.optString("extractor_key") }
            .ifBlank { "Источник" }
        val platform = root.optString("extractor_key").ifBlank { "Media" }
        val durationSec = root.optLong("duration", 0L)
        val thumbnail = root.optString("thumbnail").takeIf { it.isNotBlank() }

        val formatsJson = root.optJSONArray("formats") ?: JSONArray()
        val rawAudio = mutableListOf<ParsedStream>()
        val rawVideo = mutableListOf<ParsedStream>()
        val rawPhoto = mutableListOf<ParsedStream>()

        for (i in 0 until formatsJson.length()) {
            val f = formatsJson.optJSONObject(i) ?: continue
            val formatId = f.optString("format_id").takeIf { it.isNotBlank() } ?: continue
            val ext = f.optString("ext").lowercase()
            val vcodec = f.optString("vcodec").ifBlank { "none" }.lowercase()
            val acodec = f.optString("acodec").ifBlank { "none" }.lowercase()
            val height = f.optInt("height", 0)
            val width = f.optInt("width", 0)
            val abr = f.optDouble("abr", 0.0).takeIf { !it.isNaN() } ?: 0.0
            val tbr = f.optDouble("tbr", 0.0).takeIf { !it.isNaN() } ?: 0.0
            val size = f.optLong("filesize", 0L)
                .takeIf { it > 0L }
                ?: f.optLong("filesize_approx", 0L).coerceAtLeast(0L)

            val stream = ParsedStream(
                formatId = formatId,
                ext = ext,
                vcodec = vcodec,
                acodec = acodec,
                height = height,
                width = width,
                abr = abr,
                tbr = tbr,
                size = size
            )

            when {
                ext in IMAGE_EXTS && vcodec == "none" && acodec == "none" -> rawPhoto.add(stream)
                vcodec == "none" && acodec != "none" -> rawAudio.add(stream)
                vcodec != "none" -> rawVideo.add(stream)
            }
        }

        // Если сам ответ является прямым изображением (например, Pinterest / Instagram фото)
        val rootExt = root.optString("ext").lowercase()
        if (rawPhoto.isEmpty() && rawVideo.isEmpty() && rawAudio.isEmpty() && rootExt in IMAGE_EXTS) {
            rawPhoto.add(
                ParsedStream(
                    formatId = "best",
                    ext = rootExt,
                    vcodec = "none",
                    acodec = "none",
                    height = root.optInt("height", 0),
                    width = root.optInt("width", 0),
                    abr = 0.0,
                    tbr = 0.0,
                    size = root.optLong("filesize", 0L).coerceAtLeast(0L)
                )
            )
        }

        val bestAudio = rawAudio.maxByOrNull { it.abr.takeIf { b -> b > 0 } ?: it.tbr }
        val audioOptions = buildRealAudioOptions(rawAudio)
        val videoOptions = buildRealVideoOptions(rawVideo, bestAudio)
        val photoOptions = buildRealPhotoOptions(rawPhoto)

        return ProbedMedia(
            url = url,
            title = title,
            uploader = uploader,
            platform = platform,
            durationFormatted = if (videoOptions.isEmpty() && audioOptions.isEmpty() && photoOptions.isNotEmpty()) {
                "Фото"
            } else {
                formatDuration(durationSec)
            },
            thumbnailUrl = thumbnail,
            videoOptions = videoOptions,
            audioOptions = audioOptions,
            photoOptions = photoOptions
        )
    }

    private fun buildRealAudioOptions(streams: List<ParsedStream>): List<RealFormatOption> {
        if (streams.isEmpty()) return emptyList()

        // Группируем ТОЛЬКО по реально существующим на сервере кодекам и контейнерам.
        // Никаких фейковых MP3 или FLAC конвертаций!
        val grouped = streams.groupBy { normalizeAudioLabel(it.acodec, it.ext) }
        return grouped.map { (codecLabel, group) ->
            val best = group.maxByOrNull { it.abr.takeIf { b -> b > 0 } ?: it.tbr }!!
            val kbps = (best.abr.takeIf { it > 0 } ?: best.tbr).toInt()
            val label = if (kbps > 0) "$codecLabel · $kbps kbps" else codecLabel
            RealFormatOption(
                id = "a_${best.formatId}",
                mode = MediaMode.AUDIO,
                label = label,
                formatSelector = best.formatId,
                ext = best.ext.ifBlank { codecLabel.lowercase() },
                codec = codecLabel,
                sizeBytes = best.size,
                abrKbps = best.abr.takeIf { it > 0 } ?: best.tbr,
                needsMerge = false
            )
        }.sortedByDescending { it.abrKbps }
    }

    private fun buildRealVideoOptions(
        videoStreams: List<ParsedStream>,
        bestAudio: ParsedStream?
    ): List<RealFormatOption> {
        if (videoStreams.isEmpty()) return emptyList()

        // Строгое правило: видео без звука (video-only) исключается,
        // если на сервере нет отдельной аудиодорожки для склейки через FFmpeg.
        val valid = videoStreams.filter { v ->
            val hasBuiltInAudio = v.acodec != "none"
            hasBuiltInAudio || bestAudio != null
        }
        if (valid.isEmpty()) return emptyList()

        val byHeight = valid.groupBy { it.height }
        return byHeight.entries
            .sortedByDescending { it.key }
            .map { (height, group) ->
                val muxed = group.filter { it.acodec != "none" }
                    .maxByOrNull { it.tbr.takeIf { t -> t > 0 } ?: it.size.toDouble() }
                val bestAny = group.maxByOrNull {
                    val preferMp4 = if (it.ext == "mp4") 1.0 else 0.0
                    preferMp4 * 100000.0 + (it.tbr.takeIf { t -> t > 0 } ?: 0.0)
                }!!

                val chosen = if (muxed != null && bestAny.height <= 720) muxed else bestAny
                val needsMerge = chosen.acodec == "none"
                val selector = if (needsMerge) "${chosen.formatId}+${bestAudio!!.formatId}" else chosen.formatId
                val totalSize = if (needsMerge) {
                    val aSize = bestAudio?.size ?: 0L
                    if (chosen.size > 0L) chosen.size + aSize else 0L
                } else {
                    chosen.size
                }
                val resLabel = when {
                    height >= 2160 -> "${height}p 4K"
                    height >= 1440 -> "${height}p 2K"
                    height > 0 -> "${height}p"
                    else -> chosen.ext.uppercase().ifBlank { "Видео" }
                }
                val extTag = chosen.ext.uppercase().takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""

                RealFormatOption(
                    id = "v_${chosen.formatId}_${height}",
                    mode = MediaMode.VIDEO,
                    label = "$resLabel$extTag",
                    formatSelector = selector,
                    ext = chosen.ext.ifBlank { "mp4" },
                    codec = chosen.vcodec,
                    sizeBytes = totalSize,
                    height = height,
                    needsMerge = needsMerge
                )
            }
    }

    private fun buildRealPhotoOptions(streams: List<ParsedStream>): List<RealFormatOption> {
        if (streams.isEmpty()) return emptyList()
        return streams
            .sortedByDescending { maxOf(it.width, it.height) }
            .distinctBy { "${it.width}x${it.height}_${it.ext}" }
            .map { p ->
                val res = if (p.width > 0 && p.height > 0) "${p.width}×${p.height}" else "Оригинал"
                RealFormatOption(
                    id = "p_${p.formatId}",
                    mode = MediaMode.PHOTO,
                    label = "$res · ${p.ext.uppercase()}",
                    formatSelector = p.formatId,
                    ext = p.ext.ifBlank { "jpg" },
                    codec = "image",
                    sizeBytes = p.size,
                    height = p.height,
                    needsMerge = false
                )
            }
    }

    private fun normalizeAudioLabel(acodec: String, ext: String): String = when {
        acodec.contains("opus") -> "OPUS"
        acodec.contains("mp4a") || acodec.contains("aac") -> "AAC"
        acodec.contains("mp3") || ext == "mp3" -> "MP3"
        acodec.contains("flac") || ext == "flac" -> "FLAC"
        acodec.contains("vorbis") -> "OGG"
        acodec.contains("wav") || ext == "wav" -> "WAV"
        ext.isNotBlank() -> ext.uppercase()
        else -> acodec.uppercase().substringBefore(".")
    }

    private data class ParsedStream(
        val formatId: String,
        val ext: String,
        val vcodec: String,
        val acodec: String,
        val height: Int,
        val width: Int,
        val abr: Double,
        val tbr: Double,
        val size: Long
    )
}
