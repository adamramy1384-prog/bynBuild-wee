package com.sharitabyad.whitebar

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
import android.util.Log

/** خدمة أمامية تبقي التطبيق حياً في الخلفية. */
class OverlayService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // يجب استدعاء startForeground حتى في حالة الإيقاف
        goForeground()
        if (intent?.action == ACTION_STOP) Prefs.setEnabled(this, false)
        if (!Prefs.load(this).enabled) {
            stopSelf()
            return START_NOT_STICKY
        }
        BarHost.overlay = this
        BarHost.sync(this)
        BarHost.accessibility?.schedule(300)
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        BarHost.sync(this)
    }

    override fun onDestroy() {
        BarHost.overlay = null
        BarHost.detach()
        BarHost.accessibility?.let { BarHost.sync(it) }
        super.onDestroy()
    }

    private fun goForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "خدمة الشريط", NotificationManager.IMPORTANCE_LOW),
        )
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), flags)
        val stop = PendingIntent.getService(
            this, 1, Intent(this, OverlayService::class.java).setAction(ACTION_STOP), flags,
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_bar)
            .setContentTitle("شريط أبيض 🤍")
            .setContentText("الشريط يعمل")
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "إيقاف", stop).build())
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification)
        }
    }

    companion object {
        private const val CHANNEL = "white_bar"
        private const val ACTION_STOP = "com.sharitabyad.whitebar.STOP"

        fun start(context: Context) {
            try {
                context.startForegroundService(Intent(context, OverlayService::class.java))
            } catch (e: RuntimeException) {
                Log.e("WhiteBar", "تعذر تشغيل الخدمة", e)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayService::class.java))
        }
    }
}
