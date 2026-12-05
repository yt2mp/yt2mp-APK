package com.albis.yt2mp.download

import android.content.Context
import java.io.File

/**
 * Makes the bundled ffmpeg actually runnable.
 *
 * The library ships `libffmpeg.so` in the app's native library folder but
 * unpacks the shared objects it links against (`libavcodec`, `libavdevice`,
 * `librubberband`, …) somewhere else entirely, and never puts that folder on
 * the loader's search path. Launching the binary therefore dies with
 * "CANNOT LINK EXECUTABLE … library libavdevice.so.61 not found".
 *
 * yt-dlp discovers ffmpeg by running it and reading the version banner, so a
 * binary that cannot start is indistinguishable from one that is not there:
 * it reports "ffmpeg not found" and aborts postprocessing. The download has
 * already finished by then, which is why attempts failed at the very last step
 * and the file was thrown away.
 *
 * The fix is a small shell wrapper per tool that exports the missing
 * directories and then execs the real binary.
 */
object FfmpegBridge {

    private const val DIR = "ffbin"
    private const val ARGS = "\"\u0024@\""

    /**
     * Writes the wrappers and returns the directory to hand to
     * `--ffmpeg-location`, or null if ffmpeg is unusable — in which case the
     * caller omits the option rather than passing a broken path.
     */
    fun prepare(context: Context): File? = runCatching {
        val nativeDir = File(context.applicationInfo.nativeLibraryDir)
        if (!File(nativeDir, "libffmpeg.so").exists()) return null

        val packages = File(context.noBackupFilesDir, "youtubedl-android/packages")
        val searchPath = listOf(
            File(packages, "ffmpeg/usr/lib"),
            File(packages, "python/usr/lib"),
            nativeDir,
        ).joinToString(":") { it.absolutePath }

        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        write(File(dir, "ffmpeg"), searchPath, File(nativeDir, "libffmpeg.so"))
        write(File(dir, "ffprobe"), searchPath, File(nativeDir, "libffprobe.so"))
        dir
    }.getOrNull()

    private fun write(target: File, searchPath: String, binary: File) {
        // Rewritten every time: the native library directory changes when the
        // app is updated, so a stale wrapper would point somewhere gone.
        val script = buildString {
            appendLine("#!/system/bin/sh")
            appendLine("export LD_LIBRARY_PATH=$searchPath")
            appendLine("exec ${binary.absolutePath} $ARGS")
        }
        target.writeText(script)
        target.setExecutable(true, true)
    }
}
