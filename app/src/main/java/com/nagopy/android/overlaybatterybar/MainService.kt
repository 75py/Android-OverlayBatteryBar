package com.nagopy.android.overlaybatterybar

import android.annotation.TargetApi
import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import org.kodein.di.DIAware
import org.kodein.di.android.closestDI
import org.kodein.di.instance
import timber.log.Timber

class MainService : Service(), DIAware {

    override val di by closestDI()

    val batteryBarDelegate: BatteryBarDelegate by instance()

    val notificationManager: NotificationManager by instance()

    lateinit var n: NotificationCompat.Builder

    private val handler = android.os.Handler(Looper.getMainLooper())

    private var isForeground = false

    private val retryForeground = object : Runnable {
        override fun run() {
            startForegroundCompat(1, n.build())
            if (!isForeground) handler.postDelayed(this, RETRY_MILLIS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        Timber.d("onCreate")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            createNotificationChannel()
        }
        n = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL)
                .setContentTitle(getText(R.string.msg_running_title))
                .setContentText(getText(R.string.msg_running_text))
                .setSmallIcon(R.drawable.ic_stat_battery_unknown)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setContentIntent(PendingIntent.getActivity(this, 0,
                        Intent(this, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
                    PendingIntent.FLAG_IMMUTABLE or
                            PendingIntent.FLAG_UPDATE_CURRENT))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            n = n.setCategory(Notification.CATEGORY_SERVICE)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        }
        startForegroundCompat(1, n.build())

        batteryBarDelegate.batteryChangedCallback = { level: Int, isCharging: Boolean ->
            val iconLevel = if (isCharging) {
                level + 1000
            } else {
                level
            }
            n.setSmallIcon(R.drawable.ic_stat_battery_level, iconLevel)
            startForegroundCompat(1, n.build())
        }
    }

    /**
     * When Android restarts this service in the background, it can refuse to let it into the
     * foreground until the bar is on the screen. [onStartCommand] then tries again.
     */
    private fun startForegroundCompat(id: Int, notification: Notification) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(id, notification)
            }
            isForeground = true
        } catch (e: IllegalStateException) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || e !is ForegroundServiceStartNotAllowedException) throw e
            Timber.w(e, "Not allowed into the foreground")
            isForeground = false
        }
    }

    @TargetApi(Build.VERSION_CODES.O)
    fun createNotificationChannel() {
        val channel = NotificationChannel(NOTIFICATION_CHANNEL, getText(R.string.app_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
            enableLights(false)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            importance = NotificationManager.IMPORTANCE_LOW
        }
        notificationManager.createNotificationChannel(channel)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Timber.d("onStartCommand")

        if (batteryBarDelegate.isEnabled()) {
            batteryBarDelegate.stop()
            batteryBarDelegate.start()
            handler.removeCallbacks(retryForeground)
            if (!isForeground) {
                if (batteryBarDelegate.isShown()) {
                    handler.postDelayed(retryForeground, RETRY_MILLIS)
                } else {
                    // Without the overlay permission, there is no bar and no way into the foreground
                    stopSelf()
                }
            }
        } else {
            stopSelf()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        Timber.d("onDestroy")
        handler.removeCallbacks(retryForeground)
        batteryBarDelegate.stop()
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        batteryBarDelegate.stop()
        batteryBarDelegate.start()
    }

    override fun onBind(intent: Intent?): IBinder {
        throw RuntimeException("not implemented")
    }

    class Handler(val context: Context) {
        fun startService() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(Intent(context, MainService::class.java))
            } else {
                context.startService(Intent(context, MainService::class.java))
            }
        }
    }

    companion object {
        val NOTIFICATION_CHANNEL = "notificationChannel"
        private const val RETRY_MILLIS = 1_000L
    }

}