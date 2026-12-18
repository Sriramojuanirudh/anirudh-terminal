package com.anirudh.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementBadgeRulesTest {
    @Test
    fun definesTwelveStagesWithFiveModulesEach() {
        val stages = AchievementBadgeStore.STAGES
        assertEquals(12, stages.size)
        assertTrue(stages.all { it.moduleIds.size == 5 })
        assertEquals((1..60).map { it.toString().padStart(2, '0') }.toSet(),
            stages.flatMap { it.moduleIds }.toSet())
    }

    @Test
    fun stageRangesAreOrderedAndDoNotOverlap() {
        val stages = AchievementBadgeStore.STAGES
        assertEquals(1, stages.first().firstModule)
        assertEquals(60, stages.last().lastModule)
        stages.zipWithNext().forEach { (left, right) ->
            assertEquals(left.lastModule + 1, right.firstModule)
        }
    }
}
