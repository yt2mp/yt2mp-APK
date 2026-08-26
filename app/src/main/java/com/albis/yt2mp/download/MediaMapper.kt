package com.albis.yt2mp.download

import com.albis.yt2mp.model.Format
import com.albis.yt2mp.model.Media
import com.albis.yt2mp.model.Source
import com.yausername.youtubedl_android.mapper.VideoFormat
import com.yausername.youtubedl_android.mapper.VideoInfo

/**
 * Turns yt-dlp's format list into the two short lists the card shows.
 *
 * yt-dlp reports dozens of variants per video; showing them all would bury the
 * choice. What people decide between is "audio or video" and "how big", so
 * each height appears once, at its smallest workable size.
 */
object MediaMapper {

    private val OFFERED_HEIGHTS = listOf(2160, 1440, 1080, 720, 480, 360)

    fun from(info: VideoInfo, source: Source): Media {
        val formats = info.formats.orEmpty()

        return Media(
            title = info.fulltitle ?: info.title ?: "Untitled",
            uploader = info.uploader ?: info.extractorKey ?: "",
            durationSeconds = info.duration,
            thumbnailUrl = info.thumbnail,
            source = source,
            audio = audioFormats(formats),
            video = videoFormats(formats),
        )
    }

    private fun audioFormats(formats: List<VideoFormat>): List<Format> {
        val audioOnly = formats.filter { it.vcodec == "none" && it.acodec != "none" }
        val m4a = audioOnly.filter { it.ext == "m4a" }.maxByOrNull { it.abr }
        val bestAny = audioOnly.maxByOrNull { it.abr }
        val bytes = (m4a ?: bestAny)?.let { sizeOf(it) }

        return listOf(
            Format(
                id = FormatOptions.M4A,
                label = "M4A",
                kind = Format.Kind.Audio,
                bytes = bytes,
                note = "fastest",
            ),
            Format(
                id = FormatOptions.MP3,
                label = "MP3",
                kind = Format.Kind.Audio,
                // Roughly what a 192kbps re-encode lands at; the real size is
                // only known once ffmpeg has finished.
                bytes = bestAny?.let { estimateMp3(it) },
                note = "converts first",
            ),
        )
    }

    private fun videoFormats(formats: List<VideoFormat>): List<Format> {
        val withVideo = formats.filter { it.vcodec != "none" && it.height > 0 }
        if (withVideo.isEmpty()) return emptyList()

        val bestAudioBytes = formats
            .filter { it.vcodec == "none" && it.acodec != "none" }
            .maxByOrNull { it.abr }
            ?.let { sizeOf(it) } ?: 0L

        val available = withVideo.map { it.height }.distinct()

        return OFFERED_HEIGHTS
            .filter { height -> available.any { it >= height - 40 && it <= height + 40 } }
            .mapNotNull { height ->
                val candidates = withVideo.filter { it.height in (height - 40)..(height + 40) }
                // Must match the codec preference in FormatOptions, or the
                // size shown is not the size that gets downloaded.
                val pick = candidates.filter { it.vcodec?.startsWith("avc1") == true }
                    .minByOrNull { sizeOf(it) ?: Long.MAX_VALUE }
                    ?: candidates.filter { it.ext == "mp4" }.minByOrNull { sizeOf(it) ?: Long.MAX_VALUE }
                    ?: candidates.minByOrNull { sizeOf(it) ?: Long.MAX_VALUE }
                    ?: return@mapNotNull null

                val videoBytes = sizeOf(pick)
                Format(
                    id = height.toString(),
                    label = "${height}p",
                    kind = Format.Kind.Video,
                    // Video-only streams get merged with an audio track, so
                    // the number people see has to include both.
                    bytes = videoBytes?.let {
                        if (pick.acodec == "none") it + bestAudioBytes else it
                    },
                )
            }
    }

    private fun sizeOf(format: VideoFormat): Long? =
        format.fileSize.takeIf { it > 0 }
            ?: format.fileSizeApproximate.takeIf { it > 0 }

    private fun estimateMp3(source: VideoFormat): Long? {
        val seconds = sizeOf(source)?.let { bytes ->
            val abr = source.abr.takeIf { it > 0 } ?: return null
            bytes * 8.0 / (abr * 1000.0)
        } ?: return null
        return (seconds * 192_000 / 8).toLong()
    }
}
