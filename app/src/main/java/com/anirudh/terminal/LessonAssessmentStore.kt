package com.anirudh.terminal

import android.content.Context

internal data class LessonAssessmentStats(
    val attempts: Int = 0,
    val correctAnswers: Int = 0,
    val streak: Int = 0,
    val lastAttemptAt: Long = 0L,
    val nextReviewAt: Long = 0L
) {
    val accuracyPercent: Int
        get() = if (attempts == 0) 0 else (correctAnswers * 100) / attempts
}

/**
 * Local, profile-scoped assessment history. No network access or device permissions.
 * Review intervals: incorrect = 10 minutes; correct streaks = 1, 3, then 7 days.
 */
internal class LessonAssessmentStore(context: Context, profileId: String) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "terminal_assessment_\${profileId}", Context.MODE_PRIVATE
    )

    fun stats(lessonId: String): LessonAssessmentStats {
        val prefix = key(lessonId)
        return LessonAssessmentStats(
            attempts = prefs.getInt("\${prefix}_attempts", 0),
            correctAnswers = prefs.getInt("\${prefix}_correct", 0),
            streak = prefs.getInt("\${prefix}_streak", 0),
            lastAttemptAt = prefs.getLong("\${prefix}_last", 0L),
            nextReviewAt = prefs.getLong("\${prefix}_next", 0L)
        )
    }

    fun recordAnswer(lessonId: String, correct: Boolean, now: Long = System.currentTimeMillis()): LessonAssessmentStats {
        val old = stats(lessonId)
        val streak = if (correct) old.streak + 1 else 0
        val interval = when {
            !correct -> TEN_MINUTES
            streak == 1 -> ONE_DAY
            streak == 2 -> THREE_DAYS
            else -> SEVEN_DAYS
        }
        val updated = LessonAssessmentStats(
            attempts = old.attempts + 1,
            correctAnswers = old.correctAnswers + if (correct) 1 else 0,
            streak = streak,
            lastAttemptAt = now,
            nextReviewAt = now + interval
        )
        val prefix = key(lessonId)
        val saved = prefs.edit()
            .putInt("\${prefix}_attempts", updated.attempts)
            .putInt("\${prefix}_correct", updated.correctAnswers)
            .putInt("\${prefix}_streak", updated.streak)
            .putLong("\${prefix}_last", updated.lastAttemptAt)
            .putLong("\${prefix}_next", updated.nextReviewAt)
            .commit()
        check(saved) { "Could not save assessment progress on this device." }
        return updated
    }

    fun allStats(lessonIds: Iterable<String>): Map<String, LessonAssessmentStats> =
        lessonIds.associateWith(::stats)

    private fun key(lessonId: String) = "lesson_\${lessonId}"

    private companion object {
        const val TEN_MINUTES = 10 * 60 * 1000L
        const val ONE_DAY = 24 * 60 * 60 * 1000L
        const val THREE_DAYS = 3 * ONE_DAY
        const val SEVEN_DAYS = 7 * ONE_DAY
    }
}
