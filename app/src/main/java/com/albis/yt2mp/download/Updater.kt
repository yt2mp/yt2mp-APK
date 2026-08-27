package com.albis.yt2mp.download

import android.content.Context
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Keeps the downloader itself current.
 *
 * YouTube changes how it serves video every few weeks and the bundled yt-dlp
 * goes stale with it — downloads that worked yesterday start failing. Updating
 * it is the fix, and it happens without shipping a new APK because only the
 * yt-dlp binary is replaced.
 */
object Updater {

    sealed interface Result {
        data class Updated(val version: String?) : Result
        data object AlreadyCurrent : Result
        data class Failed(val message: String) : Result
    }

    fun currentVersion(context: Context): String? =
        runCatching { YoutubeDL.version(context) }.getOrNull()

    /**
     * Replaces the downloader shipped inside the APK the first time the app
     * runs, before the user asks for anything.
     *
     * This is not a nicety. The bundled yt-dlp is fixed at build time, and
     * YouTube stops honouring old builds: measured on device, the bundled
     * 2025.11.12 answers "HTTP Error 403: Forbidden" for the media itself
     * while the current build downloads the same track fine. Without this a
     * fresh install looks broken — the card appears, then every download
     * fails — and the fix would be a Settings button nobody knows to press.
     *
     * Runs once per install, quietly: no spinner, no message. A failure is
     * ignored because the manual button in Settings is still there, and a
     * download that would have worked anyway should not be blocked by it.
     */
    suspend fun updateOnFirstRunIfNeeded(context: Context) = bootstrapLock.withLock {
        val prefs = context.getSharedPreferences("updater", Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_BOOTSTRAPPED, false)) return@withLock

        // Launch and the first download both call this; the lock makes the
        // second one wait for the first rather than start a second update.
        val result = update(context)
        // Only remember success: a failed attempt (no network on first launch)
        // should be retried next time rather than leaving a stale downloader.
        if (result !is Result.Failed) {
            prefs.edit().putBoolean(KEY_BOOTSTRAPPED, true).apply()
        }
    }

    private const val KEY_BOOTSTRAPPED = "bootstrapped"

    private val bootstrapLock = Mutex()

    suspend fun update(context: Context): Result = withContext(Dispatchers.IO) {
        if (Engine.ensureReady(context) !is Engine.Ready.Yes) {
            return@withContext Result.Failed("The downloader isn't ready yet.")
        }

        runCatching {
            YoutubeDL.updateYoutubeDL(context, YoutubeDL.UpdateChannel.STABLE)
        }.fold(
            onSuccess = { status ->
                when (status) {
                    YoutubeDL.UpdateStatus.DONE -> Result.Updated(currentVersion(context))
                    else -> Result.AlreadyCurrent
                }
            },
            onFailure = { error ->
                val raw = (error.message ?: "").lowercase()
                Result.Failed(
                    when {
                        "network" in raw || "unable" in raw || "timed out" in raw ->
                            "Couldn't reach the update server. Check your connection."
                        else -> "The update didn't go through. Try again."
                    }
                )
            },
        )
    }
}
