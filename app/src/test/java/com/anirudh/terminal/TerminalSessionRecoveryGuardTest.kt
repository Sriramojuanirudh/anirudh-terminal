package com.anirudh.terminal

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalSessionRecoveryGuardTest {

    @Test
    fun onlyOneShellStartCanBePendingAtATime() {
        val guard = TerminalSessionRecoveryGuard()

        assertTrue(guard.tryBeginStart())
        assertFalse(guard.tryBeginStart())

        guard.finishStart()

        assertTrue(guard.tryBeginStart())
        guard.finishStart()
    }

    @Test
    fun staleSessionCallbackIsRejectedAfterReplacement() {
        val guard = TerminalSessionRecoveryGuard()
        val oldSession = Any()
        val replacementSession = Any()

        assertTrue(guard.isCurrentSession(oldSession, oldSession))
        assertFalse(guard.isCurrentSession(replacementSession, oldSession))
        assertTrue(guard.isCurrentSession(replacementSession, replacementSession))
        assertNotSame(oldSession, replacementSession)
    }

    @Test
    fun callbackForCurrentSessionIsAcceptedByIdentity() {
        val guard = TerminalSessionRecoveryGuard()
        val currentSession = Any()

        assertSame(currentSession, currentSession)
        assertTrue(guard.isCurrentSession(currentSession, currentSession))
    }
}
