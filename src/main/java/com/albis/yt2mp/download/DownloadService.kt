package com.albis.yt2mp.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import kotlinx.coroutines.flow.combine
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.albis.yt2mp.MainActivity
import com.albis.yt2mp.R
import com.albis.yt2mp.model.Progress
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Keeps downloads alive when the app is not on screen, and puts the running
 * total in the notification shade so progress is visible from anywhere.
 */
class DownloadService : LifecycleService() {

    override fun onCreate() {
        super.onCreate()
        createChannel()

        lifecycleScope.launch {
            combine(DownloadCoordinator.state, DownloadCoordinator.converting) { jobs, converting -> jobs to converting }
                .collectLatest { (jobs, converting) ->
                    val active = jobs.values.filter { it.progress is Progress.Running }
                    if (active.isEmpty() && converting == 0) {
                        releaseWake()
                        ServiceCompat.stopForeground(this@DownloadService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    } else {
                        holdWake()
                        notify(buildNotification(active, converting))
                    }
                }
        }

        // A finished download gets its own line in the shade, so it is known without opening the app.
        lifecycleScope.launch {
            var seen = emptySet<String>()
            DownloadCoordinator.state.collect { jobs ->
                jobs.values.filter { it.progress is Progress.Done && it.key !in seen }.forEach {
                    seen = seen + it.key
                    announceDone(it)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        val active = DownloadCoordinator.state.value.values
            .filter { it.progress is Progress.Running }
        val converting = DownloadCoordinator.converting.value

        if (active.isEmpty() && converting == 0) {
            stopSelf()
            return START_NOT_STICKY
        }

        notify(buildNotification(active, converting))
        return START_STICKY
    }

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }

    private fun notify(notification: Notification) {
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            },
        )
    }

    private fun buildNotification(active: List<DownloadCoordinator.Job>, converting: Int): Notification {
        val first = active.firstOrNull()
        val fraction = (first?.progress as? Progress.Running)?.fraction ?: 0f
        val percent = (fraction * 100).toInt()

        val title = when {
            active.isEmpty() -> if (converting == 1) "Converting a file" else "Converting $converting files"
            active.size + converting == 1 -> first!!.title
            else -> "${active.size + converting} jobs running"
        }

        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(if (active.isEmpty()) "Working on your phone" else "$percent%")
            .setProgress(100, percent, active.isEmpty())
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(open)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private var wake: PowerManager.WakeLock? = null

    // Keeps the CPU awake with the screen off; released the moment the last job ends.
    private fun holdWake() {
        if (wake?.isHeld == true) return
        wake = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "yt2mp:work")
            .apply { acquire(2 * 60 * 60 * 1000L) }
    }

    private fun releaseWake() {
        wake?.takeIf { it.isHeld }?.release()
        wake = null
    }

    override fun onDestroy() {
        releaseWake()
        super.onDestroy()
    }

    private fun announceDone(job: DownloadCoordinator.Job) {
        val open = PendingIntent.getActivity(
            this, 1, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(this, DONE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Saved")
            .setContentText(job.title)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        runCatching { getSystemService(NotificationManager::class.java).notify(job.key.hashCode(), n) }
    }

    private fun createChannel() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(DONE_CHANNEL_ID, "Finished", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Tells you when a download is saved."
            },
        )
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Downloads",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Shows how far along a download is."
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "downloads"
        private const val DONE_CHANNEL_ID = "finished"
        private const val NOTIFICATION_ID = 1

        /**
         * Brings the service up when work starts and lets it retire when the
         * last transfer finishes.
         */
        fun sync(context: Context) {
            val intent = Intent(context, DownloadService::class.java)
            if (DownloadCoordinator.activeCount > 0) {
                context.startForegroundService(intent)
            } else {
                context.stopService(intent)
            }
        }
    }
}
