package com.albis.yt2mp.download

import android.content.Context
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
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
