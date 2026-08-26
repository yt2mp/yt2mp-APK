package com.albis.yt2mp.download

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/**
 * Moves a finished file out of the app's cache and into the user's Downloads
 * folder.
 *
 * yt-dlp is a child process, so it can only write to a real path — it knows
 * nothing about MediaStore. It downloads into the cache (no permission
 * needed), then the file is copied through MediaStore, which on API 29+ also
 * needs no permission and registers the file with the system on the way in.
 */
object MediaStoreSink {

    private const val FOLDER = "yt2mp"

    data class Saved(val uri: Uri, val displayName: String)

    fun save(context: Context, source: File): Result<Saved> = runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, source.name)
            put(MediaStore.Downloads.MIME_TYPE, mimeTypeOf(source.extension))
            put(
                MediaStore.Downloads.RELATIVE_PATH,
                "${Environment.DIRECTORY_DOWNLOADS}/$FOLDER",
            )
            // Hides the row until the bytes are actually there, so nothing
            // tries to play a half-written file.
            put(MediaStore.Downloads.IS_PENDING, 1)
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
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
            ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) },
            null,
            null,
        )

        source.delete()
        Saved(uri, source.name)
    }

    private fun mimeTypeOf(extension: String): String = when (extension.lowercase()) {
        "m4a" -> "audio/mp4"
        "mp3" -> "audio/mpeg"
        "opus" -> "audio/opus"
        "ogg" -> "audio/ogg"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        else -> "video/mp4"
    }
}
