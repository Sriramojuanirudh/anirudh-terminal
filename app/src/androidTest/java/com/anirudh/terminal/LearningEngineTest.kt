package com.anirudh.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LearningEngineTest {
    @Test
    fun returnsNullForEmptyCurriculum() {
        assertNull(LearningEngine.recommend(emptyList(), now = 100L))
    }

    @Test
    fun dueReviewTakesPriorityOverNewModules() {
        val modules = listOf(
            module("01", order = 0, completed = false, attempts = 1, correct = 0, streak = 0, next = 50L),
            module("02", order = 1, completed = false)
        )

        val result = LearningEngine.recommend(modules, now = 100L)

        assertEquals("01", result?.moduleId)
        assertEquals(RecommendationKind.REVIEW_DUE, result?.kind)
    }

    @Test
    fun oldestDueReviewWinsDeterministically() {
        val modules = listOf(
            module("02", order = 1, completed = true, attempts = 1, correct = 1, streak = 1, next = 80L),
            module("01", order = 0, completed = true, attempts = 1, correct = 0, streak = 0, next = 20L)
        )

        assertEquals("01", LearningEngine.recommend(modules, now = 100L)?.moduleId)
    }

    @Test
    fun weakMasteredEvidenceIsRemediatedBeforeNewContent() {
        val weak = module("04", order = 4, completed = true, attempts = 5, correct = 0, streak = 0, next = 500L)
        val newModule = module("05", order = 5, completed = false)

        val result = LearningEngine.recommend(listOf(newModule, weak), now = 100L)

        assertEquals("04", result?.moduleId)
        assertEquals(RecommendationKind.REMEDIATION, result?.kind)
    }

    @Test
    fun selectsFirstIncompleteModuleByCurriculumOrder() {
        val modules = listOf(
            module("03", order = 2, completed = false),
            module("02", order = 1, completed = false),
            module("01", order = 0, completed = true)
        )

        assertEquals("02", LearningEngine.recommend(modules, now = 100L)?.moduleId)
    }

    @Test
    fun completedCurriculumRecommendsLowestEvidenceForConsolidation() {
        val modules = listOf(
            module("01", order = 0, completed = true, attempts = 5, correct = 5, streak = 3),
            module("02", order = 1, completed = true, attempts = 5, correct = 0, streak = 0)
        )

        val result = LearningEngine.recommend(modules, now = 100L)

        assertEquals("02", result?.moduleId)
        assertEquals(RecommendationKind.CONSOLIDATION, result?.kind)
    }

    @Test
    fun masteryUsesSmoothedEvidenceAndRequiresRepeatedSuccess() {
        val early = module("01", order = 0, completed = true, attempts = 2, correct = 2, streak = 2)
        val mastered = module("02", order = 1, completed = true, attempts = 5, correct = 5, streak = 2)

        assertEquals("BUILDING EVIDENCE", early.masteryLabel)
        assertEquals("MASTERED", mastered.masteryLabel)
        assertEquals(85, mastered.masteryPercent)
    }

    private fun module(
        id: String,
        order: Int,
        completed: Boolean = false,
        attempts: Int = 0,
        correct: Int = 0,
        streak: Int = 0,
        next: Long = Long.MAX_VALUE
    ) = LearningModuleSnapshot(
        id = id,
        title = "Module $id",
        order = order,
        completed = completed,
        attempts = attempts,
        correctAnswers = correct,
        correctStreak = streak,
        nextReviewAt = next
    )
}
