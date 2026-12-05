package com.albis.yt2mp.fake

import com.albis.yt2mp.model.Format
import com.albis.yt2mp.model.Media
import com.albis.yt2mp.model.Source

/**
 * Stand-in data so the screens can be judged before the download engine is
 * wired up. Deleting this file is the whole removal step.
 */
object FakePreviewData {

    val media = Media(
        title = "Rick Astley - Never Gonna Give You Up (Official Video) (4K Remaster)",
        uploader = "Rick Astley",
        durationSeconds = 213,
        thumbnailUrl = "https://i.ytimg.com/vi/dQw4w9WgXcQ/maxresdefault.jpg",
        source = Source.YouTube,
        audio = listOf(
            // M4A first and filled: YouTube already serves AAC, so saving it
            // as-is skips conversion entirely.
            Format("m4a", "M4A", Format.Kind.Audio, 3_355_443, note = "fastest"),
            Format("mp3", "MP3", Format.Kind.Audio, 3_460_300, note = "converts first"),
        ),
        video = listOf(
            Format("2160", "2160p", Format.Kind.Video, 362_100_000),
            Format("1440", "1440p", Format.Kind.Video, 154_560_000),
            Format("1080", "1080p", Format.Kind.Video, 80_950_000),
            Format("720", "720p", Format.Kind.Video, 26_430_000),
        ),
    )

    fun forSource(source: Source) = media.copy(source = source)
}
