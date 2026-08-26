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
            DownloadCoordinator.state.collectLatest { jobs ->
                val active = jobs.values.filter { it.progress is Progress.Running }
                if (active.isEmpty()) {
                    ServiceCompat.stopForeground(this@DownloadService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                } else {
                    notify(buildNotification(active))
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        val active = DownloadCoordinator.state.value.values
            .filter { it.progress is Progress.Running }

        if (active.isEmpty()) {
            stopSelf()
            return START_NOT_STICKY
        }

        notify(buildNotification(active))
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

    private fun buildNotification(active: List<DownloadCoordinator.Job>): Notification {
        val first = active.first()
        val fraction = (first.progress as? Progress.Running)?.fraction ?: 0f
        val percent = (fraction * 100).toInt()

        val title = if (active.size == 1) {
            first.title
        } else {
            "${active.size} downloads"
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
            .setContentText("$percent%")
            .setProgress(100, percent, false)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(open)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun createChannel() {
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
