package com.albis.yt2mp.download

import com.albis.yt2mp.model.Format
import com.albis.yt2mp.model.VideoCodec
import com.yausername.youtubedl_android.YoutubeDLRequest

/**
 * yt-dlp switches for one chosen format.
 *
 * The audio side deliberately avoids `-x`: that hands the file to ffmpeg and
 * re-encodes it. YouTube already serves AAC in an M4A container, so picking
 * that stream directly means no conversion runs at all — the download simply
 * ends. MP3 is offered but costs a full re-encode, which on a mid-range phone
 * is heat and minutes of waiting.
 */
object FormatOptions {

    const val M4A = "m4a"
    const val MP3 = "mp3"

    fun apply(request: YoutubeDLRequest, format: Format, codec: VideoCodec = VideoCodec.H264) {
        when (format.kind) {
            Format.Kind.Audio -> audio(request, format.id)
            Format.Kind.Video -> video(request, format.id, codec)
        }
    }

    private fun audio(request: YoutubeDLRequest, id: String) {
        if (id == MP3) {
            // The one path that re-encodes, and only because the user asked
            // for a container YouTube does not serve.
            request.addOption("-f", "bestaudio/best")
            request.addOption("-x")
            request.addOption("--audio-format", "mp3")
            request.addOption("--audio-quality", "0")
        } else {
            // Falls back to any audio-only stream, then remuxes rather than
            // re-encodes, so the slow path stays off unless it has to run.
            request.addOption("-f", "bestaudio[ext=m4a]/bestaudio")
            request.addOption("--remux-video", "m4a")
        }
        request.addOption("--embed-metadata")
    }

    private fun video(request: YoutubeDLRequest, id: String, codec: VideoCodec) {
        val height = id.toIntOrNull()
        val vcodec = if (codec == VideoCodec.Av1) "av01" else "avc1"
        if (height != null) {
            // H.264 first, even though AV1 and VP9 are smaller at the same
            // height. A mid-range phone decodes H.264 in hardware and plays it
            // cold; AV1 falls back to software, which stutters and drains the
            // battery. Size is the wrong thing to optimise here.
            // The exact height, not a cap: H.264 stops at 1080p, so a cap would
            // hand a "1440p" row a smaller file than the card promised.
            request.addOption(
                "-f",
                "bestvideo[height=$height][vcodec^=$vcodec][protocol=https]+bestaudio[ext=m4a]/" +
                    "bestvideo[height<=$height][vcodec^=avc1][protocol=https]+bestaudio[ext=m4a]/" +
                    "bestvideo[height<=$height][ext=mp4][protocol=https]+bestaudio[ext=m4a]/" +
                    "bestvideo[height<=$height]+bestaudio/" +
                    "best[height<=$height]/best",
            )
        } else {
            request.addOption(
                "-f",
                "bestvideo[vcodec^=$vcodec][protocol=https]+bestaudio[ext=m4a]/" +
                    "bestvideo[vcodec^=avc1][protocol=https]+bestaudio[ext=m4a]/" +
                    "bestvideo[ext=mp4]+bestaudio[ext=m4a]/best",
            )
        }
        request.addOption("--merge-output-format", "mp4")
    }
}
