package com.enmedia.app.engine

import org.json.JSONArray
import org.json.JSONObject

object FormatParser {

    private val IMAGE_EXTS = setOf(
        "jpg", "jpeg", "png", "webp", "gif",
        "bmp", "avif", "heic", "heif", "tiff", "tif", "svg"
    )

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
                ext == "gif" -> rawPhoto.add(stream)
                ext in IMAGE_EXTS && vcodec == "none" && acodec == "none" -> rawPhoto.add(stream)
                vcodec == "none" && acodec != "none" -> rawAudio.add(stream)
                vcodec != "none" -> rawVideo.add(stream)
                ext in IMAGE_EXTS -> rawPhoto.add(stream)
            }
        }

        val rootExt = root.optString("ext").lowercase()
        val rootUrl = root.optString("url").lowercase()
        val inferredExt = rootExt.takeIf { it in IMAGE_EXTS }
            ?: IMAGE_EXTS.firstOrNull { rootUrl.substringBefore("?").endsWith(".$it") }

        if (rawPhoto.isEmpty() && rawVideo.isEmpty() && rawAudio.isEmpty()) {
            if (inferredExt != null) {
                rawPhoto.add(
                    ParsedStream(
                        formatId = "best",
                        ext = inferredExt,
                        vcodec = "none",
                        acodec = "none",
                        height = root.optInt("height", 0),
                        width = root.optInt("width", 0),
                        abr = 0.0,
                        tbr = 0.0,
                        size = root.optLong("filesize", 0L).coerceAtLeast(0L)
                    )
                )
            } else {
                val thumbs = root.optJSONArray("thumbnails")
                if (thumbs != null && thumbs.length() > 0) {
                    var bestW = 0
                    var bestH = 0
                    var bestExt = "jpg"
                    for (i in 0 until thumbs.length()) {
                        val t = thumbs.optJSONObject(i) ?: continue
                        val tw = t.optInt("width", 0)
                        val th = t.optInt("height", 0)
                        val tu = t.optString("url").lowercase().substringBefore("?")
                        if (maxOf(tw, th) >= maxOf(bestW, bestH)) {
                            bestW = tw
                            bestH = th
                            bestExt = IMAGE_EXTS.firstOrNull { tu.endsWith(".$it") } ?: "jpg"
                        }
                    }
                    if (bestW > 0 || bestH > 0) {
                        rawPhoto.add(
                            ParsedStream(
                                formatId = "best",
                                ext = bestExt,
                                vcodec = "none",
                                acodec = "none",
                                height = bestH,
                                width = bestW,
                                abr = 0.0,
                                tbr = 0.0,
                                size = 0L
                            )
                        )
                    }
                }
            }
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
                if (photoOptions.any { it.ext == "gif" }) "GIF" else "Фото"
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

        val withAudioOrMergeable = videoStreams.filter { v ->
            v.acodec != "none" || bestAudio != null
        }

        // Если на сервере есть звук (YouTube и т.п.) — не показываем видео без звука.
        // Если звука нет вообще (Pinterest-пины, GIF-циклы, Reddit/X анимации) — показываем честно с пометкой.
        val allowSilent = withAudioOrMergeable.isEmpty()
        val valid = if (allowSilent) videoStreams else withAudioOrMergeable

        val byQuality = valid.groupBy { stream ->
            val side = if (stream.width > 0 && stream.height > 0) {
                minOf(stream.width, stream.height)
            } else {
                stream.height
            }
            "${side}_${stream.ext}"
        }

        return byQuality.entries
            .sortedByDescending { (_, group) ->
                val sample = group.first()
                if (sample.width > 0 && sample.height > 0) minOf(sample.width, sample.height)
                else sample.height
            }
            .map { (_, group) ->
                val muxed = group.filter { it.acodec != "none" }
                    .maxByOrNull { it.tbr.takeIf { t -> t > 0 } ?: it.size.toDouble() }
                val bestAny = group.maxByOrNull {
                    it.tbr.takeIf { t -> t > 0 } ?: it.size.toDouble()
                }!!

                val quality = if (bestAny.width > 0 && bestAny.height > 0) {
                    minOf(bestAny.width, bestAny.height)
                } else {
                    bestAny.height
                }

                val chosen = if (muxed != null && quality <= 720) muxed else bestAny
                val needsMerge = chosen.acodec == "none" && bestAudio != null
                val selector = if (needsMerge) {
                    "${chosen.formatId}+${bestAudio!!.formatId}"
                } else {
                    chosen.formatId
                }
                val totalSize = if (needsMerge) {
                    val aSize = bestAudio?.size ?: 0L
                    if (chosen.size > 0L) chosen.size + aSize else 0L
                } else {
                    chosen.size
                }
                val resLabel = when {
                    quality >= 2160 -> "${quality}p 4K"
                    quality >= 1440 -> "${quality}p 2K"
                    quality > 0 -> "${quality}p"
                    else -> chosen.ext.uppercase().ifBlank { "Видео" }
                }
                val extTag = chosen.ext.uppercase().takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
                val silentTag = if (allowSilent) " · без звука" else ""

                RealFormatOption(
                    id = "v_${chosen.formatId}_${quality}_${chosen.ext}",
                    mode = MediaMode.VIDEO,
                    label = "$resLabel$extTag$silentTag",
                    formatSelector = selector,
                    ext = chosen.ext.ifBlank { "mp4" },
                    codec = chosen.vcodec,
                    sizeBytes = totalSize,
                    height = quality,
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
                val extLabel = p.ext.uppercase().ifBlank { "JPG" }
                RealFormatOption(
                    id = "p_${p.formatId}_${p.ext}",
                    mode = MediaMode.PHOTO,
                    label = "$res · $extLabel",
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
        acodec.contains("alac") -> "ALAC"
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
