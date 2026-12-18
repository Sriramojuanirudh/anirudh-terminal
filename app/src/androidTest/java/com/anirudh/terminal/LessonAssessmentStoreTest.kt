package com.anirudh.terminal

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LessonAssessmentStoreTest {
    @Test
    fun recordsAttemptsAndSchedulesSpacedReviewsPerProfile() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val profileId = "assessment_test_profile"
        context.getSharedPreferences("terminal_assessment_\${profileId}", Context.MODE_PRIVATE)
            .edit().clear().commit()

        try {
            val store = LessonAssessmentStore(context, profileId)
            val first = store.recordAnswer("01", correct = false, now = 1_000L)
            assertEquals(1, first.attempts)
            assertEquals(0, first.correctAnswers)
            assertEquals(0, first.streak)
            assertEquals(601_000L, first.nextReviewAt)

            val second = store.recordAnswer("01", correct = true, now = 700_000L)
            assertEquals(2, second.attempts)
            assertEquals(1, second.correctAnswers)
            assertEquals(1, second.streak)
            assertEquals(700_000L + 86_400_000L, second.nextReviewAt)

            val third = store.recordAnswer("01", correct = true, now = 800_000L)
            assertEquals(2, third.streak)
            assertEquals(800_000L + 259_200_000L, third.nextReviewAt)
            assertEquals(66, third.accuracyPercent)

            val reloaded = LessonAssessmentStore(context, profileId).stats("01")
            assertEquals(third, reloaded)
        } finally {
            context.getSharedPreferences("terminal_assessment_\${profileId}", Context.MODE_PRIVATE)
                .edit().clear().commit()
        }
    }
}
