package com.albis.yt2mp.download

import android.content.Context
import com.albis.yt2mp.model.Format
import com.albis.yt2mp.model.Progress
import com.albis.yt2mp.model.VideoCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Owns every in-flight download.
 *
 * Lives outside the UI so a transfer keeps running while the app is in the
 * background, and so progress survives the screen being rebuilt.
 */
object DownloadCoordinator {

    data class Job(
        val key: String,
        val url: String,
        val format: Format,
        val title: String,
        val processId: String,
        val saveLocation: String,
        val codec: VideoCodec,
        val progress: Progress,
    )

    private val scope = CoroutineScope(SupervisorJob())
    private val jobs = MutableStateFlow<Map<String, Job>>(emptyMap())
    private val running = mutableMapOf<String, kotlinx.coroutines.Job>()

    val state: StateFlow<Map<String, Job>> = jobs

    /** Conversions in progress; they share the service so they survive the app going to the background. */
    val converting = MutableStateFlow(0)

    val activeCount: Int
        get() = jobs.value.values.count { it.progress is Progress.Running } + converting.value

    fun convertingChanged(context: Context, delta: Int) {
        converting.update { (it + delta).coerceAtLeast(0) }
        DownloadService.sync(context.applicationContext)
    }

    fun progressOf(key: String): Progress = jobs.value[key]?.progress ?: Progress.Idle

    fun start(
        context: Context,
        url: String,
        title: String,
        format: Format,
        saveLocation: String,
        codec: VideoCodec = VideoCodec.H264,
        key: String = format.id,
    ) {
        if (jobs.value[key]?.progress is Progress.Running) return

        val processId = UUID.randomUUID().toString()
        val app = context.applicationContext

        jobs.update {
            it + (key to Job(key, url, format, title, processId, saveLocation, codec, Progress.Running(0f, format.bytes)))
        }
        DownloadService.sync(app)

        running[key] = scope.launch {
            val result = Engine.download(app, url, format, processId, saveLocation, codec) { fraction ->
                jobs.update { current ->
                    val job = current[key] ?: return@update current
                    // A stopped or paused job can still receive one late tick
                    // from the process it was told to end.
                    if (job.progress !is Progress.Running) current
                    else current + (key to job.copy(progress = Progress.Running(fraction, format.bytes)))
                }
            }

            jobs.update { current ->
                val job = current[key] ?: return@update current
                result.onSuccess {
                    com.albis.yt2mp.data.HistoryStore.add(
                        app,
                        com.albis.yt2mp.data.HistoryEntry(
                            title = job.title,
                            url = url,
                            label = format.label,
                            isAudio = format.kind == Format.Kind.Audio,
                            at = System.currentTimeMillis(),
                        ),
                    )
                }
                val next = result.fold(
                    onSuccess = { Progress.Done(it.displayName) },
                    onFailure = { error ->
                        if (error is Engine.Canceled) Progress.Stopped
                        else Progress.Failed(error.message ?: "That didn't work.")
                    },
                )
                current + (key to job.copy(progress = next))
            }
            running.remove(key)
            DownloadService.sync(app)
        }
    }

    fun stop(context: Context, key: String) {
        val job = jobs.value[key] ?: return
        Engine.cancel(job.processId)
        running.remove(key)?.cancel()
        jobs.update { it + (key to job.copy(progress = Progress.Stopped)) }
        DownloadService.sync(context.applicationContext)
    }

    fun retry(context: Context, key: String) {
        val job = jobs.value[key] ?: return
        clear(key)
        start(context, job.url, job.title, job.format, job.saveLocation, job.codec, key)
    }

    fun clear(key: String) {
        running.remove(key)?.cancel()
        jobs.update { it - key }
    }

    fun clearAll() {
        jobs.value.values.forEach { Engine.cancel(it.processId) }
        running.values.forEach { it.cancel() }
        running.clear()
        jobs.value = emptyMap()
    }
}
