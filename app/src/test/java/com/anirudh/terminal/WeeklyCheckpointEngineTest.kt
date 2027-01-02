package com.anirudh.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyCheckpointEngineTest {
    private val modules = (1..20).map { it.toString().padStart(2, '0') }

    @Test
    fun selectsOnlyCompletedKnownModules() {
        val selected = WeeklyCheckpointEngine.selectModuleIds(
            completedModuleIds = setOf("01", "03", "99"),
            availableModuleIds = modules,
            weekStartEpochDay = 20_000L
        )
        assertEquals(setOf("01", "03"), selected.toSet())
    }

    @Test
    fun selectsAtMostFiveQuestions() {
        val selected = WeeklyCheckpointEngine.selectModuleIds(
            completedModuleIds = modules.toSet(),
            availableModuleIds = modules,
            weekStartEpochDay = 20_000L
        )
        assertEquals(5, selected.size)
    }

    @Test
    fun selectionIsStableWithinTheSameWeek() {
        val first = WeeklyCheckpointEngine.selectModuleIds(modules.toSet(), modules, 20_000L)
        val second = WeeklyCheckpointEngine.selectModuleIds(modules.toSet(), modules, 20_000L)
        assertEquals(first, second)
    }

    @Test
    fun returnsAllEligibleModulesWhenFewerThanFiveAreCompleted() {
        val selected = WeeklyCheckpointEngine.selectModuleIds(
            completedModuleIds = setOf("01", "02", "03"),
            availableModuleIds = modules,
            weekStartEpochDay = 20_000L
        )
        assertEquals(3, selected.size)
        assertTrue(selected.all { it in setOf("01", "02", "03") })
    }
}
