package com.anirudh.terminal

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * Sends a local reminder to revisit due lessons and retry a knowledge check.
 * It does not upload learner progress or require a network connection.
 */
internal class WeeklyLearningReviewWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!TerminalNotifications.hasPermission(applicationContext)) return Result.success()

        val preferences = applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastReminderAt = preferences.getLong(KEY_LAST_REMINDER_AT, 0L)
        if (!WeeklyLearningReviewPolicy.shouldNotify(lastReminderAt, now)) return Result.success()

        val saved = preferences.edit().putLong(KEY_LAST_REMINDER_AT, now).commit()
        if (!saved) return Result.retry()

        TerminalNotifications.show(
            applicationContext,
            TerminalNotifications.CHANNEL_LEARNING_REVIEW,
            NOTIFICATION_ID,
            "Your weekly learning review is ready",
            "Open ANIRUDH TERMINAL → Learn. Revisit due modules, retry a knowledge check and strengthen your mastery. Your learning progress stays on this device."
        )
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "anirudh_terminal_weekly_learning_review"
        private const val PREFERENCES = "terminal_weekly_learning_review"
        private const val KEY_LAST_REMINDER_AT = "last_reminder_at"
        private const val NOTIFICATION_ID = 81061
    }
}

internal object WeeklyLearningReviewPolicy {
    val INTERVAL_MILLIS: Long = TimeUnit.DAYS.toMillis(7)

    fun shouldNotify(lastReminderAt: Long, now: Long): Boolean {
        if (now < lastReminderAt) return false
        return lastReminderAt <= 0L || now - lastReminderAt >= INTERVAL_MILLIS
    }
}
