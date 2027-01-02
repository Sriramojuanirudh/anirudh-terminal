package com.anirudh.terminal

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyCheckpointStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val profileId = "weekly_checkpoint_store_test"
    private val preferences = context.getSharedPreferences("terminal_learning_$profileId", Context.MODE_PRIVATE)

    @Test
    fun savesAndReadsWeeklyScore() {
        preferences.edit().clear().commit()
        try {
            val store = WeeklyCheckpointStore(context, profileId)
            assertTrue(store.completeWeek(20_000L, 4))
            val record = store.history().single()
            assertEquals(20_000L, record.weekStartEpochDay)
            assertEquals(4, record.score)
        } finally {
            preferences.edit().clear().commit()
        }
    }

    @Test
    fun completionForTheSameWeekIsIdempotent() {
        preferences.edit().clear().commit()
        try {
            val store = WeeklyCheckpointStore(context, profileId)
            assertTrue(store.completeWeek(20_000L, 4))
            assertTrue(store.completeWeek(20_000L, 2))
            assertEquals(1, store.history().size)
            assertEquals(4, store.history().single().score)
        } finally {
            preferences.edit().clear().commit()
        }
    }

    @Test
    fun rejectsInvalidWeekAndScore() {
        preferences.edit().clear().commit()
        try {
            val store = WeeklyCheckpointStore(context, profileId)
            assertFalse(store.completeWeek(-1L, 4))
            assertFalse(store.completeWeek(20_000L, 6))
            assertTrue(store.history().isEmpty())
        } finally {
            preferences.edit().clear().commit()
        }
    }

    @Test
    fun retainsOnlyTheMostRecentFiftyTwoWeeks() {
        preferences.edit().clear().commit()
        try {
            val store = WeeklyCheckpointStore(context, profileId)
            for (week in 1L..60L) {
                assertTrue(store.completeWeek(week, (week % 6L).toInt().coerceAtMost(5)))
            }
            val history = store.history()
            assertEquals(52, history.size)
            assertEquals(9L, history.first().weekStartEpochDay)
            assertEquals(60L, history.last().weekStartEpochDay)
        } finally {
            preferences.edit().clear().commit()
        }
    }
}
