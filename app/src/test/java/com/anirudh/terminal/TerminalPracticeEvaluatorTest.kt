package com.anirudh.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalPracticeEvaluatorTest {
    @Test
    fun catalogHasUniqueLessonIds() {
        val ids = TerminalPracticeCatalog.challenges.map { it.lessonId }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(20, ids.size)
    }

    @Test
    fun acceptsCanonicalAndAlternativeCommands() {
        val greeting = TerminalPracticeCatalog.forLesson("01")!!
        assertTrue(TerminalPracticeEvaluator.isCorrect(greeting, "echo Hello, world!"))
        assertTrue(TerminalPracticeEvaluator.isCorrect(greeting, "  echo   Hello, world!  "))
        assertFalse(TerminalPracticeEvaluator.isCorrect(greeting, "ECHO Hello, world!"))

        val spacedPath = TerminalPracticeCatalog.forLesson("04")!!
        assertTrue(TerminalPracticeEvaluator.isCorrect(spacedPath, "cd 'My Projects'"))
    }

    @Test
    fun rejectsBlankAndNearMissAnswers() {
        val challenge = TerminalPracticeCatalog.forLesson("03")!!
        assertFalse(TerminalPracticeEvaluator.isCorrect(challenge, ""))
        assertFalse(TerminalPracticeEvaluator.isCorrect(challenge, "cd /"))
        assertFalse(TerminalPracticeEvaluator.isCorrect(challenge, "cd ..; rm -rf /"))
    }

    @Test
    fun everyPracticeAnswerIsReadOnlyOrLowRisk() {
        val forbidden = listOf("rm ", "sudo ", "curl ", "wget ", "mkfs", "dd if=", "reboot", "shutdown")
        TerminalPracticeCatalog.challenges.forEach { challenge ->
            challenge.acceptedAnswers.forEach { answer ->
                assertTrue("Unsafe answer in " + challenge.lessonId + ": " + answer,
                    forbidden.none { answer.lowercase().contains(it) })
            }
        }
    }

    @Test
    fun completedCountIncludesOnlyKnownPracticeChallenges() {
        assertEquals(0, TerminalPracticeCatalog.completedCount(emptySet()))
        assertEquals(2, TerminalPracticeCatalog.completedCount(setOf("01", "02", "unknown")))
        assertEquals(20, TerminalPracticeCatalog.completedCount(
            TerminalPracticeCatalog.challenges.map { it.lessonId }.toSet()
        ))
    }

    @Test
    fun normalizesWhitespaceWithoutChangingCommandCase() {
        assertEquals("git switch -c feature/docs",
            TerminalPracticeEvaluator.normalize("  git   switch -c   feature/docs  "))
    }
}
