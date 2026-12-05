package com.albis.yt2mp.model

import java.util.Locale

/** One video inside a playlist. */
data class PlaylistEntry(
    val id: String,
    val title: String,
    val url: String,
    val durationSeconds: Int?,
)

data class Playlist(
    val title: String,
    val uploader: String,
    val entries: List<PlaylistEntry>,
)

/** A fetched video, trimmed to what the result card actually shows. */
data class Media(
    val title: String,
    val uploader: String,
    val durationSeconds: Int,
    val thumbnailUrl: String?,
    val source: Source,
    val audio: List<Format>,
    val video: List<Format>,
)

data class Format(
    val id: String,
    val label: String,
    val kind: Kind,
    /** Null when the site doesn't report one — shown as an em dash, not zero. */
    val bytes: Long?,
    /** Sits next to the label so a codec name never stands alone. */
    val note: String? = null,
    /** Per-codec sizes for a video row; null when YouTube has no such stream. */
    val h264Bytes: Long? = null,
    val av1Bytes: Long? = null,
) {
    enum class Kind { Audio, Video }
}

/**
 * yt-dlp runs as a child process that cannot be suspended and resumed, so
 * there is deliberately no paused state — offering one would be a button that
 * lies.
 */
sealed interface Progress {
    data object Idle : Progress

    data class Running(val fraction: Float, val bytes: Long?) : Progress

    data class Done(val displayPath: String) : Progress

    data object Stopped : Progress

    data class Failed(val message: String) : Progress
}

// Figures are compared against each other, not read aloud, so they stay in a
// fixed locale rather than following the phone's decimal separator.
private val FIGURES = Locale.US

/** Which video codec a download asks for. H.264 plays on every phone; AV1 is smaller. */
enum class VideoCodec(val id: String, val label: String) {
    H264("h264", "H.264"),
    Av1("av1", "AV1");

    companion object {
        fun parse(id: String?) = entries.firstOrNull { it.id == id } ?: H264
    }
}

fun formatBytes(bytes: Long?): String {
    if (bytes == null || bytes <= 0) return "—"
    val mb = bytes / 1_048_576.0
    return if (mb >= 1024) {
        String.format(FIGURES, "%.1f GB", mb / 1024)
    } else {
        String.format(FIGURES, "%.1f MB", mb)
    }
}

fun formatDuration(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) {
        String.format(FIGURES, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(FIGURES, "%d:%02d", m, s)
    }
}
