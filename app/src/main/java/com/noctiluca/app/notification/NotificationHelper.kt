package com.noctiluca.app.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.noctiluca.app.MainActivity
import com.noctiluca.app.R

class NotificationHelper(private val context: Context) {
    companion object {
        const val CHANNEL_SPACE_WEATHER = "space_weather_alerts"
        const val CHANNEL_EXPEDITION_SYNC = "expedition_sync"
        private const val NOTIFICATION_ID_KP_ALERT = 1001
        private const val NOTIFICATION_ID_SYNC = 1002
    }

    fun ensureChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val spaceChannel = NotificationChannel(
            CHANNEL_SPACE_WEATHER,
            "Space Weather & Aurora Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when planetary Kp geomagnetic activity crosses your threshold."
        }
        val syncChannel = NotificationChannel(
            CHANNEL_EXPEDITION_SYNC,
            "Expedition Sync & Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Status updates for background field-log synchronization."
        }
        manager.createNotificationChannel(spaceChannel)
        manager.createNotificationChannel(syncChannel)
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showSpaceWeatherAlert(title: String, body: String): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannels()
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_KP_ALERT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_SPACE_WEATHER)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_KP_ALERT, notification)
        return true
    }

    fun showExpeditionSyncNotification(title: String, body: String): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannels()
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_SYNC,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_EXPEDITION_SYNC)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_SYNC, notification)
        return true
    }
}
