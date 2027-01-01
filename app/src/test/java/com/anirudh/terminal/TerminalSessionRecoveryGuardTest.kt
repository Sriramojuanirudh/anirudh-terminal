package com.anirudh.terminal

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger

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
    fun concurrentStartRequestsAllowExactlyOneWinner() {
        val guard = TerminalSessionRecoveryGuard()
        val ready = CountDownLatch(16)
        val start = CountDownLatch(1)
        val winners = AtomicInteger(0)
        val threads = List(16) {
            Thread {
                ready.countDown()
                start.await()
                if (guard.tryBeginStart()) winners.incrementAndGet()
            }.apply { start() }
        }

        ready.await()
        start.countDown()
        threads.forEach { it.join() }

        assertTrue(winners.get() == 1)
        guard.finishStart()
    }
}
