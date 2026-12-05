package com.albis.yt2mp.download

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.albis.yt2mp.data.SaveLocation
import java.io.File

/**
 * Moves a finished file out of the app's cache and into public storage.
 *
 * yt-dlp is a child process, so it can only write to a real path — it knows
 * nothing about MediaStore. It downloads into the cache (no permission
 * needed), then the file is copied through MediaStore, which on API 29+ also
 * needs no permission and registers the file with the system on the way in.
 *
 * The destination depends on two things: whether the file is audio, and the
 * user's [SaveLocation] choice. Audio dropped into the Music collection is
 * what makes phone music players list it; the Downloads collection is where
 * the Files app and browsers look. A player that scans folders itself (most of
 * them) then finds the song. MYT is the exception — its code never scans, so
 * it only lists its own downloads and nothing here changes that.
 */
object MediaStoreSink {

    private const val FOLDER = "yt2mp"

    data class Saved(val uri: Uri, val displayName: String)

    /**
     * @param isAudio true for m4a/mp3 downloads; false for video. Only audio is
     *   ever placed in the Music library — a video there would confuse players.
     */
    fun save(
        context: Context,
        source: File,
        saveLocation: String,
        isAudio: Boolean,
    ): Result<Saved> = runCatching {
        val targets = destinationsFor(saveLocation, isAudio)

        var primary: Saved? = null
        for (target in targets) {
            val saved = writeCopy(context, source, target)
            if (primary == null) primary = saved
        }

        source.delete()
        primary ?: error("No destination was configured for this download.")
    }

    /**
     * The one or more places a finished file is written. The first is treated
     * as primary (its uri is returned for "open" / "show"); the rest are extra
     * copies. Video never goes to the Music library regardless of the setting.
     */
    private fun destinationsFor(saveLocation: String, isAudio: Boolean): List<Target> {
        val downloads = Target(
            collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            relativePath = "${Environment.DIRECTORY_DOWNLOADS}/$FOLDER",
        )
        if (!isAudio) return listOf(downloads)

        val music = Target(
            collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            relativePath = "${Environment.DIRECTORY_MUSIC}/$FOLDER",
        )

        return when (saveLocation) {
            SaveLocation.FILES_ONLY -> listOf(downloads)
            SaveLocation.MUSIC_AND_FILES -> listOf(music, downloads)
            // The third destination is the same Music library, so it is not a
            // third physical copy — Music already covers the folder players
            // browse. Kept as its own case so the intent stays clear.
            SaveLocation.PLAYERS_MUSIC_FILES -> listOf(music, downloads)
            else -> listOf(music, downloads)
        }
    }

    private data class Target(val collection: Uri, val relativePath: String)

    private fun writeCopy(context: Context, source: File, target: Target): Saved {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, source.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeTypeOf(source.extension))
            put(MediaStore.MediaColumns.RELATIVE_PATH, target.relativePath)
            // Hides the row until the bytes are actually there, so nothing
            // tries to play a half-written file.
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(target.collection, values)
            ?: error("Could not create the file")

        try {
            resolver.openOutputStream(uri).use { out ->
                requireNotNull(out) { "Could not open the file for writing" }
                source.inputStream().use { it.copyTo(out) }
            }
        } catch (e: Throwable) {
            resolver.delete(uri, null, null)
            throw e
        }

        resolver.update(
            uri,
            ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
            null,
            null,
        )

        return Saved(uri, source.name)
    }

    private fun mimeTypeOf(extension: String): String = when (extension.lowercase()) {
        "m4a" -> "audio/mp4"
        "mp3" -> "audio/mpeg"
        "opus" -> "audio/opus"
        "ogg" -> "audio/ogg"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "wav" -> "audio/x-wav"
        "flac" -> "audio/flac"
        "aac" -> "audio/aac"
        "aiff" -> "audio/aiff"
        "ac3" -> "audio/ac3"
        "mov" -> "video/quicktime"
        "avi" -> "video/x-msvideo"
        "ts" -> "video/mp2t"
        "gif" -> "image/gif"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "bmp" -> "image/bmp"
        "tiff" -> "image/tiff"
        else -> "video/mp4"
    }
}
