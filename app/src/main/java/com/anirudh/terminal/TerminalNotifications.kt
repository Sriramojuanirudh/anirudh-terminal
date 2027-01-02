package com.anirudh.terminal

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

internal object TerminalNotifications {
    const val CHANNEL_ACHIEVEMENTS = "learning_achievements"
    const val CHANNEL_UPDATES = "weekly_quality_updates"
    const val CHANNEL_LEARNING_REVIEW = "weekly_learning_review"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ACHIEVEMENTS, "Learning achievements", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Stage badges earned through completed assessments." }
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_UPDATES, "Weekly app quality reports", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Results from scheduled ANIRUDH TERMINAL quality checks." }
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_LEARNING_REVIEW, "Weekly learning review", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "A gentle reminder to revisit due lessons and knowledge checks." }
        )
    }

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun show(context: Context, channelId: String, notificationId: Int, title: String, message: String) {
        if (!hasPermission(context)) return
        ensureChannels(context)
        val openApp = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(Notification.BigTextStyle().bigText(message))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(notificationId, notification)
    }

    fun showBadge(context: Context, badge: LearningStageBadge) {
        show(
            context,
            CHANNEL_ACHIEVEMENTS,
            badge.id.hashCode(),
            "Achievement unlocked: ${badge.title}",
            if (badge.id == "course_complete") {
                "${badge.description}. You completed the entire 60-module curriculum."
            } else {
                "${badge.description}. You passed every assessment in this stage."
            }
        )
    }
}
