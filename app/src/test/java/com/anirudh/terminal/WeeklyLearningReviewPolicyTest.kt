package com.anirudh.terminal

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyLearningReviewPolicyTest {
    @Test
    fun firstReminderIsEligible() {
        assertTrue(WeeklyLearningReviewPolicy.shouldNotify(0L, 1_000L))
    }

    @Test
    fun reminderIsNotRepeatedBeforeSevenDays() {
        val last = 10_000L
        assertFalse(
            WeeklyLearningReviewPolicy.shouldNotify(
                last,
                last + WeeklyLearningReviewPolicy.INTERVAL_MILLIS - 1L
            )
        )
    }

    @Test
    fun reminderBecomesEligibleAtSevenDays() {
        val last = 10_000L
        assertTrue(
            WeeklyLearningReviewPolicy.shouldNotify(
                last,
                last + WeeklyLearningReviewPolicy.INTERVAL_MILLIS
            )
        )
    }

    @Test
    fun clockMovingBackwardsDoesNotTriggerDuplicateReminder() {
        assertFalse(WeeklyLearningReviewPolicy.shouldNotify(20_000L, 19_999L))
    }
}
