package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

fun showIntruderNotification(context: android.content.Context) {
    val channelId = "clock_sec_channel"
    val notificationId = 1025

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val name = "Security Alerts"
        val descText = "Vault and Lock Notifications"
        val importance = NotificationManager.IMPORTANCE_HIGH
        val channel = NotificationChannel(channelId, name, importance).apply {
            description = descText
        }
        val notificationManager: NotificationManager =
            context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    val builder = NotificationCompat.Builder(context, channelId)
        .setSmallIcon(android.R.drawable.stat_sys_warning)
        .setContentTitle("Security Warning")
        .setContentText("Multiple failed access attempts detected on your Clock app.")
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)

    try {
        with(NotificationManagerCompat.from(context)) {
            // Check POST_NOTIFICATIONS permissions if target is 33+
            notify(notificationId, builder.build())
        }
    } catch (e: SecurityException) {
        // Safe fail
    }
}
