package com.albis.yt2mp.download

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Turns a file from the phone into another format with the bundled ffmpeg,
 * all on the phone. The format list is the desktop converter's, trimmed to
 * what a phone's ffmpeg build and a phone's use for it make sense.
 */
object Converter {

    enum class Kind { Video, Audio, Image }

    enum class Group(val title: String) { Video("Video"), Animation("Animation"), Audio("Audio"), Image("Image") }

    class Target(
        val id: String,
        val label: String,
        val hint: String,
        val group: Group,
        val ext: String,
        /** ffmpeg output options for this format. */
        val args: List<String>,
    )

    private val AAC = listOf("-c:a", "aac", "-b:a", "192k")
    private val H264 = listOf("-c:v", "libx264", "-preset", "veryfast", "-crf", "23", "-pix_fmt", "yuv420p")
    private val ANIMATED_FILTER = listOf("-vf", "fps=12,scale=480:-2:flags=lanczos", "-an")

    val TARGETS: List<Target> = listOf(
        Target("mp4", "MP4", "Plays everywhere", Group.Video, "mp4", H264 + AAC + listOf("-movflags", "+faststart")),
        Target("mkv", "MKV", "Keeps every track", Group.Video, "mkv", H264 + AAC),
        Target("webm", "WebM", "For the web", Group.Video, "webm",
            listOf("-c:v", "libvpx-vp9", "-crf", "32", "-b:v", "0", "-c:a", "libopus", "-b:a", "128k")),
        Target("mov", "MOV", "Apple and editing", Group.Video, "mov", H264 + AAC),
        Target("avi", "AVI", "Older players, TVs", Group.Video, "avi",
            listOf("-c:v", "mpeg4", "-q:v", "4", "-c:a", "libmp3lame", "-q:a", "4")),
        Target("ts", "TS", "Broadcast, streams", Group.Video, "ts", H264 + AAC),

        Target("gif", "GIF", "Loops, no sound", Group.Animation, "gif", ANIMATED_FILTER + listOf("-loop", "0")),
        Target("webpanim", "WebP", "Animated, small", Group.Animation, "webp",
            listOf("-c:v", "libwebp_anim", "-loop", "0") + ANIMATED_FILTER),

        Target("mp3", "MP3", "Plays everywhere", Group.Audio, "mp3", listOf("-vn", "-c:a", "libmp3lame", "-q:a", "2")),
        Target("m4a", "M4A", "Apple, small", Group.Audio, "m4a", listOf("-vn") + AAC),
        Target("wav", "WAV", "Uncompressed", Group.Audio, "wav", listOf("-vn", "-c:a", "pcm_s16le")),
        Target("flac", "FLAC", "Lossless", Group.Audio, "flac", listOf("-vn", "-c:a", "flac")),
        Target("opus", "Opus", "Smallest", Group.Audio, "opus", listOf("-vn", "-c:a", "libopus", "-b:a", "128k")),
        Target("ogg", "OGG", "Open, Vorbis", Group.Audio, "ogg", listOf("-vn", "-c:a", "libvorbis", "-q:a", "5")),
        Target("aac", "AAC", "Raw AAC", Group.Audio, "aac", listOf("-vn") + AAC),
        Target("aiff", "AIFF", "Mac uncompressed", Group.Audio, "aiff", listOf("-vn", "-c:a", "pcm_s16be")),
        Target("ac3", "AC3", "Dolby Digital", Group.Audio, "ac3", listOf("-vn", "-c:a", "ac3", "-b:a", "192k")),

        Target("png", "PNG", "Lossless", Group.Image, "png", listOf("-frames:v", "1")),
        Target("jpg", "JPG", "Photos, small", Group.Image, "jpg", listOf("-frames:v", "1", "-q:v", "2")),
        Target("webp", "WebP", "Web, smaller", Group.Image, "webp", listOf("-frames:v", "1", "-q:v", "80")),
        Target("bmp", "BMP", "Uncompressed", Group.Image, "bmp", listOf("-frames:v", "1")),
        Target("tiff", "TIFF", "Print, archives", Group.Image, "tiff", listOf("-frames:v", "1")),
    )

    fun target(id: String): Target? = TARGETS.firstOrNull { it.id == id }

    /** What a file can become. */
    fun accepts(target: Target, kind: Kind): Boolean = when (kind) {
        Kind.Video -> true
        Kind.Audio -> target.group == Group.Audio || target.id in listOf("mp4", "mkv", "mov", "webm")
        Kind.Image -> target.group == Group.Image || target.id == "gif"
    }

    /**
     * Whether picking [target] for the whole list should change this file.
     * Everything it can become, except the two odd ones that need picking on
     * purpose: a still from a video, and a video made from a song.
     */
    fun natural(target: Target, kind: Kind): Boolean = accepts(target, kind) && when (kind) {
        Kind.Video -> target.group != Group.Image
        Kind.Audio -> target.group == Group.Audio
        Kind.Image -> true
    }

    fun hintFor(target: Target, kind: Kind?): String = when {
        kind == Kind.Audio && target.group == Group.Video -> "With a black picture"
        kind == Kind.Video && target.group == Group.Image -> "A still from the video"
        else -> target.hint
    }

    fun kindOf(mime: String?): Kind? = when {
        mime == null -> null
        mime.startsWith("video/") -> Kind.Video
        mime.startsWith("audio/") -> Kind.Audio
        mime.startsWith("image/") -> Kind.Image
        else -> null
    }

    data class Picked(val uri: Uri, val name: String, val kind: Kind)

    fun describe(context: Context, uri: Uri): Picked? {
        val resolver = context.contentResolver
        val kind = kindOf(resolver.getType(uri)) ?: return null
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: uri.lastPathSegment ?: "file"
        return Picked(uri, name, kind)
    }

    class Failure(message: String) : Exception(message)

    /** Converts one file and files the result like a download. [onProgress] gets 0..1. */
    suspend fun convert(
        context: Context,
        file: Picked,
        target: Target,
        saveLocation: String,
        onProgress: (Float) -> Unit,
    ): Result<MediaStoreSink.Saved> = withContext(Dispatchers.IO) {
        runCatching {
            check(Engine.ensureReady(context) is Engine.Ready.Yes) { "The converter isn't ready yet." }
            val tools = FfmpegBridge.prepare(context) ?: throw Failure("The converter can't start on this phone.")
            val work = File(context.cacheDir, "convert/${System.nanoTime()}").apply { mkdirs() }

            try {
                val input = File(work, "in." + file.name.substringAfterLast('.', "bin").take(8))
                context.contentResolver.openInputStream(file.uri)?.use { src ->
                    input.outputStream().use { src.copyTo(it) }
                } ?: throw Failure("Couldn't open that file.")

                val base = file.name.substringBeforeLast('.').replace(Regex("""[\\/:*?"<>|]"""), "_").take(100)
                val output = File(work, "$base.${target.ext}")
                val seconds = durationOf(tools, input)

                val command = buildList {
                    // Run through sh: Android refuses to exec a script from app data directly.
                    add("/system/bin/sh")
                    add(File(tools, "ffmpeg").absolutePath)
                    addAll(listOf("-y", "-hide_banner", "-loglevel", "error", "-i", input.absolutePath))
                    // A song becoming a video needs a picture to carry.
                    if (file.kind == Kind.Audio && target.group == Group.Video) {
                        addAll(listOf("-f", "lavfi", "-i", "color=c=black:s=640x360:r=2", "-shortest", "-map", "1:v", "-map", "0:a"))
                    }
                    addAll(target.args)
                    addAll(listOf("-progress", "pipe:1", "-nostats", output.absolutePath))
                }
                val job = kotlin.coroutines.coroutineContext[kotlinx.coroutines.Job]
                val process = ProcessBuilder(command).redirectErrorStream(false).start()
                val errors = StringBuilder()
                val errorReader = Thread { process.errorStream.bufferedReader().forEachLine { errors.appendLine(it) } }
                    .also { it.start() }

                try {
                    process.inputStream.bufferedReader().forEachLine { line ->
                        // A stop reaches here as a cancelled coroutine.
                        if (job?.isActive == false) {
                            process.destroy()
                            throw CancellationException("stopped")
                        }
                        if (line.startsWith("out_time_us=") && seconds > 0) {
                            val us = line.removePrefix("out_time_us=").toLongOrNull() ?: return@forEachLine
                            onProgress((us / 1_000_000.0 / seconds).toFloat().coerceIn(0f, 0.99f))
                        }
                    }
                    if (process.waitFor() != 0) {
                        throw Failure(readable(errors.toString()))
                    }
                } finally {
                    process.destroy()
                    errorReader.join(500)
                }

                if (!output.exists() || output.length() == 0L) throw Failure("The conversion made an empty file.")
                onProgress(1f)
                MediaStoreSink.save(
                    context = context,
                    source = output,
                    saveLocation = saveLocation,
                    isAudio = target.group == Group.Audio,
                ).getOrThrow()
            } finally {
                work.deleteRecursively()
            }
        }
    }

    private fun durationOf(tools: File, input: File): Double = runCatching {
        val p = ProcessBuilder(
            "/system/bin/sh", File(tools, "ffprobe").absolutePath, "-v", "error", "-show_entries", "format=duration",
            "-of", "default=nw=1:nk=1", input.absolutePath,
        ).start()
        val text = p.inputStream.bufferedReader().use { it.readText() }.trim()
        p.waitFor()
        text.toDoubleOrNull() ?: 0.0
    }.getOrDefault(0.0)

    /** ffmpeg's last complaint, made short. */
    private fun readable(stderr: String): String {
        android.util.Log.e("Converter", stderr)
        val last = stderr.lines().lastOrNull { it.isNotBlank() }.orEmpty().lowercase()
        return when {
            "encoder" in last && "not found" in last || "unknown encoder" in last ->
                "This phone's converter can't make that format. Try another one."
            "invalid data" in last || "moov atom" in last -> "That file looks damaged or isn't something it can read."
            "no space" in last -> "Your phone is out of space."
            "does not contain any stream" in last || "output file does not contain" in last ->
                "That file has nothing to turn into this format."
            else -> "That didn't convert. Try another format."
        }
    }
}
