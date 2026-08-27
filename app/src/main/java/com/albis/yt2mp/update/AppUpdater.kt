package com.albis.yt2mp.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.albis.yt2mp.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Updates the app itself, the way the desktop build does: ask GitHub what the
 * latest release is, and offer it.
 *
 * Android cannot swap an installed app out from under itself the way the
 * desktop updater can — every install from outside Play goes through the
 * system's own confirmation screen. So this downloads the APK and hands it to
 * that screen; the user taps Install once. Nothing is installed silently.
 *
 * Distinct from [com.albis.yt2mp.download.Updater], which replaces the
 * bundled yt-dlp binary. This one replaces yt2mp.
 */
object AppUpdater {

    private const val API =
        "https://api.github.com/repos/Albis0/yt2mp-APK/releases/latest"
    private const val RELEASES_PAGE =
        "https://github.com/Albis0/yt2mp-APK/releases/latest"

    sealed interface Result {
        /** A newer release exists; [version] is what the user is offered. */
        data class Available(val version: String, val notes: String?, val apkUrl: String) : Result
        data object UpToDate : Result
        data class Failed(val message: String) : Result
    }

    /** What the user is running now, e.g. "0.1.3". */
    fun currentVersion(): String = BuildConfig.VERSION_NAME

    suspend fun check(): Result = withContext(Dispatchers.IO) {
        runCatching {
            val body = get(API)
            val json = JSONObject(body)

            // A repo with no releases yet answers 404 with a "message" field
            // rather than a release object; treat that as "nothing newer"
            // instead of showing the user an error they cannot act on.
            val tag = json.optString("tag_name").ifBlank { return@runCatching Result.UpToDate }
            val latest = tag.removePrefix("v")

            val apk = json.optJSONArray("assets")?.let { assets ->
                (0 until assets.length())
                    .map { assets.getJSONObject(it) }
                    .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                    ?.optString("browser_download_url")
            }

            when {
                !isNewer(latest, currentVersion()) -> Result.UpToDate
                apk.isNullOrBlank() -> Result.UpToDate
                else -> Result.Available(latest, json.optString("body").takeIf { it.isNotBlank() }, apk)
            }
        }.getOrElse {
            Result.Failed("Couldn't check for updates. Check your connection.")
        }
    }

    /**
     * Downloads the release APK and opens the system installer for it.
     *
     * @return null on success (the installer is now on screen), or a
     *   plain-language message describing what went wrong.
     */
    suspend fun downloadAndInstall(
        context: Context,
        update: Result.Available,
        onProgress: (Float) -> Unit,
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "update").apply { mkdirs() }
            // Named after the version so a finished download can be reused.
            // That matters on the common path: Android asks the user to allow
            // installs from this app, and returning from that prompt would
            // otherwise mean downloading a hundred megabytes a second time.
            val target = File(dir, "yt2mp-${update.version}.apk")

            val expected = contentLengthOf(update.apkUrl)
            if (target.isFile && expected > 0 && target.length() == expected) {
                onProgress(1f)
                launchInstaller(context, target)
                return@runCatching null
            }
            // Anything else in here is a half-finished or superseded download.
            dir.listFiles()?.forEach { if (it != target) it.delete() }

            val connection = (URL(update.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
            }
            connection.inputStream.use { input ->
                val total = connection.contentLengthLong
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var copied = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        copied += read
                        if (total > 0) onProgress(copied.toFloat() / total)
                    }
                }
            }

            launchInstaller(context, target)
            null
        }.getOrElse {
            "The download didn't finish. Try again."
        }
    }

    /**
     * Whether the system will let the app open an installer at all.
     *
     * Android blocks installs from outside Play until the user turns this on
     * per app. The first Update therefore lands on a system prompt, and the
     * UI needs to explain that rather than look stuck.
     */
    fun canRequestInstall(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    /** Size the server reports, used to tell a complete file from a partial one. */
    private fun contentLengthOf(url: String): Long = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "HEAD"
            connectTimeout = 10_000
            readTimeout = 10_000
            instanceFollowRedirects = true
        }
        connection.contentLengthLong.also { connection.disconnect() }
    }.getOrDefault(-1L)

    private fun launchInstaller(context: Context, apk: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.updates",
            apk,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            // Read permission travels with the intent: the installer is a
            // different app and cannot otherwise open a file in our cache.
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /** Opens the releases page, for when installing in-app isn't possible. */
    fun openReleasesPage(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_PAGE))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    /**
     * Compares dotted versions numerically, so 0.1.10 counts as newer than
     * 0.1.9 — string comparison gets that backwards.
     */
    internal fun isNewer(candidate: String, current: String): Boolean {
        val a = candidate.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val b = current.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun get(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        return connection.inputStream.bufferedReader().use { it.readText() }
    }
}
