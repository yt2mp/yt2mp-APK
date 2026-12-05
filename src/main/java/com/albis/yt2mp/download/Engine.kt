package com.albis.yt2mp.download

import android.content.Context
import android.util.Log
import com.albis.yt2mp.model.Format
import com.albis.yt2mp.model.Media
import com.albis.yt2mp.model.Playlist
import com.albis.yt2mp.model.PlaylistEntry
import com.albis.yt2mp.model.Source
import com.albis.yt2mp.model.VideoCodec
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "Engine"

/**
 * Wraps yt-dlp. Everything here blocks a thread and must stay off the main one.
 */
object Engine {

    sealed interface Ready {
        data object Yes : Ready
        data class No(val message: String) : Ready
        data object Unknown : Ready
    }

    @Volatile
    var ready: Ready = Ready.Unknown
        private set

    private val initLock = Mutex()

    /** A playlist of fifty must not start fifty python processes on a phone. */
    private val slots = kotlinx.coroutines.sync.Semaphore(2)

    /**
     * Unpacks the bundled python and ffmpeg on first run. Safe to call more
     * than once; the library itself no-ops after the first success.
     */
    suspend fun ensureReady(context: Context): Ready = initLock.withLock {
        if (ready is Ready.Yes) return@withLock ready

        withContext(Dispatchers.IO) {
            ready = try {
                YoutubeDL.init(context)
                FFmpeg.init(context)
                Ready.Yes
            } catch (e: Throwable) {
                Log.e(TAG, "engine init failed", e)
                Ready.No(friendlyError(e))
            }
        }
        ready
    }

    suspend fun fetch(context: Context, url: String, source: Source): Result<Media> =
        withContext(Dispatchers.IO) {
            runCatching {
                check(ensureReady(context) is Ready.Yes) { "The downloader isn't ready yet." }
                val info = YoutubeDL.getInfo(YoutubeDLRequest(url).apply {
                    addOption("--no-playlist")
                    applyFastYoutube(this, url)
                    addOption("--socket-timeout", "10")
                    addOption("-R", "1")
                })
                MediaMapper.from(info, source)
            }.recoverCatching { throw FriendlyError(friendlyError(it), it) }
        }

    /** True for a link that names a playlist and no single video to start from. */
    fun isPlaylistLink(url: String): Boolean {
        val u = runCatching { java.net.URI(url) }.getOrNull() ?: return false
        if (!isYouTube(url)) return false
        val query = u.rawQuery.orEmpty().split('&')
        val hasList = query.any { it.startsWith("list=") && it.length > 5 }
        val hasVideo = query.any { it.startsWith("v=") } || u.host.orEmpty().endsWith("youtu.be")
        return hasList && (!hasVideo || u.path == "/playlist") && !query.any { it.startsWith("list=RD") }
    }

    /** The entries of a playlist, read without touching each video. */
    suspend fun fetchPlaylist(context: Context, url: String): Result<Playlist> =
        withContext(Dispatchers.IO) {
            runCatching {
                check(ensureReady(context) is Ready.Yes) { "The downloader isn't ready yet." }
                val request = YoutubeDLRequest(url).apply {
                    addOption("--flat-playlist")
                    addOption("-J")
                    addOption("--no-update")
                    addOption("--socket-timeout", "10")
                    addOption("-R", "1")
                }
                val json = org.json.JSONObject(YoutubeDL.execute(request).out)
                val array = json.optJSONArray("entries") ?: error("That playlist is empty.")
                val entries = (0 until array.length()).mapNotNull { i ->
                    val e = array.optJSONObject(i) ?: return@mapNotNull null
                    val id = e.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    PlaylistEntry(
                        id = id,
                        title = e.optString("title").ifBlank { id },
                        url = "https://www.youtube.com/watch?v=$id",
                        durationSeconds = e.optDouble("duration").takeIf { !it.isNaN() }?.toInt(),
                    )
                }
                check(entries.isNotEmpty()) { "That playlist is empty." }
                Playlist(
                    title = json.optString("title").ifBlank { "Playlist" },
                    uploader = json.optString("uploader").ifBlank { json.optString("channel") },
                    entries = entries,
                )
            }.recoverCatching { throw FriendlyError(friendlyError(it), it) }
        }

    /** The first YouTube result for some search words, or null if there is none. */
    suspend fun firstSearchResult(context: Context, words: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                check(ensureReady(context) is Ready.Yes) { "The downloader isn't ready yet." }
                val request = YoutubeDLRequest("ytsearch1:$words").apply {
                    addOption("--flat-playlist")
                    addOption("--print", "id")
                    addOption("--no-update")
                }
                YoutubeDL.execute(request).out.lineSequence()
                    .map { it.trim() }.firstOrNull { it.isNotEmpty() }
                    ?.let { "https://www.youtube.com/watch?v=$it" }
            }.getOrNull()
        }

    /**
     * Runs one download to completion and hands the file to MediaStore.
     *
     * [processId] is what cancellation targets, so it must be unique per
     * attempt rather than per format.
     */
    suspend fun download(
        context: Context,
        url: String,
        format: Format,
        processId: String,
        saveLocation: String,
        codec: VideoCodec,
        onProgress: (Float) -> Unit,
    ): Result<MediaStoreSink.Saved> = withContext(Dispatchers.IO) {
        slots.acquire()
        runCatching {
            check(ensureReady(context) is Ready.Yes) { "The downloader isn't ready yet." }
            // If the one-time refresh is still running, wait for it: the
            // bundled build gets 403s from YouTube, so starting now would fail.
            Updater.updateOnFirstRunIfNeeded(context)

            // A Spotify song downloads from the YouTube Music copy found for it.
            val url = if (Spotify.isTrackUrl(url)) Spotify.youtubeUrl(url) else url

            // A scratch folder per attempt keeps the finished file easy to
            // find afterwards — yt-dlp decides the final extension itself.
            val workDir = File(context.cacheDir, "dl/$processId").apply { mkdirs() }

            try {
                // Overrides the library's own --ffmpeg-location, which points
                // straight at a binary that cannot start. Last one wins.
                val ffmpegDir = FfmpegBridge.prepare(context)

                val request = YoutubeDLRequest(url).apply {
                    addOption("--no-playlist")
                    // Same clients as the fetch, as on desktop: the default ones now
                    // reset the connection mid-download without a PO token.
                    applyFastYoutube(this, url)
                    ffmpegDir?.let { addOption("--ffmpeg-location", it.absolutePath) }
                    addOption("--no-mtime")
                    addOption("-o", "${workDir.absolutePath}/%(title).100s.%(ext)s")
                    addOption("--socket-timeout", "10")
                    addOption("-R", "5")
                    // Small ranged requests ride out the resets a mobile link throws at one long transfer.
                    addOption("--http-chunk-size", "2M")
                    FormatOptions.apply(this, format, codec)
                }

                YoutubeDL.execute(request, processId) { progress, _, _ ->
                    if (progress >= 0f) onProgress(progress / 100f)
                }

                val produced = workDir.listFiles()
                    ?.filter { it.isFile && it.length() > 0 }
                    ?.maxByOrNull { it.length() }
                    ?: error("The download finished but no file was produced.")

                MediaStoreSink.save(
                    context = context,
                    source = produced,
                    saveLocation = saveLocation,
                    isAudio = format.kind == Format.Kind.Audio,
                ).getOrThrow()
            } finally {
                workDir.deleteRecursively()
            }
        }.recoverCatching {
            Log.e(TAG, "download failed", it)
            throw asFriendly(it)
        }.also { slots.release() }
    }

    /**
     * Asks YouTube the way the desktop app does ("android,default").
     *
     * The VR-only client used here before is not enough any more: without a
     * PO token YouTube hands it a single 360p stream, so every video offered
     * one quality and no sizes. This pair returns the full list.
     *
     * Only YouTube is touched; every other site keeps yt-dlp's own defaults.
     */
    private fun applyFastYoutube(request: YoutubeDLRequest, url: String) {
        if (!isYouTube(url)) return
        request.addOption("--extractor-args", "youtube:player_client=android,default")
        // The bundled binary is older than yt-dlp's 90-day warning window, so
        // it prints an update notice that nobody can act on from inside the app.
        request.addOption("--no-update")
    }

    private fun isYouTube(url: String): Boolean {
        val host = runCatching { java.net.URI(url).host }.getOrNull()?.lowercase() ?: return false
        return host.endsWith("youtube.com") || host.endsWith("youtu.be") ||
            host.endsWith("youtube-nocookie.com")
    }

    fun cancel(processId: String): Boolean = runCatching {
        YoutubeDL.destroyProcessById(processId)
    }.getOrDefault(false)

    class FriendlyError(message: String, cause: Throwable? = null) : Exception(message, cause)

    class Canceled : Exception("Stopped")

    private fun asFriendly(e: Throwable): Throwable = when (e) {
        is YoutubeDL.CanceledException -> Canceled()
        is FriendlyError -> e
        is Spotify.Failure -> FriendlyError(e.message ?: "That didn't work.", e)
        else -> FriendlyError(friendlyError(e), e)
    }

    /**
     * yt-dlp's stderr is written for people who run it in a terminal. The
     * audience here mostly won't know what a codec or an extractor is, so the
     * few failures that actually mean something get plain wording and the rest
     * collapse into one honest sentence.
     */
    private fun friendlyError(e: Throwable): String {
        val raw = (e.message ?: "").lowercase()
        return when {
            "unable to download webpage" in raw ||
                "network" in raw ||
                "timed out" in raw ||
                "connection" in raw ->
                "Couldn't reach the site. Check your connection and try again."

            "video unavailable" in raw || "not available" in raw ->
                "That video isn't available any more."

            "private video" in raw || "sign in" in raw || "login" in raw ->
                "That one is private, so it can't be downloaded."

            "is not a valid url" in raw || "unsupported url" in raw ->
                "That link doesn't look like something this can open."

            "no space left" in raw ->
                "Your phone is out of space."

            "requested format" in raw ->
                "That quality isn't available for this video. Try another one."

            // Worth its own wording: the download itself succeeded and only
            // the conversion step failed, so "try again" is misleading advice.
            "ffmpeg not found" in raw || "postprocessing" in raw ->
                "The file downloaded but couldn't be converted. Try M4A instead."

            else -> "That didn't work. Try again in a moment."
        }
    }
}
