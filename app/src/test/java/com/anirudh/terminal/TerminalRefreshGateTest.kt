package com.anirudh.terminal

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalRefreshGateTest {
    @Test
    fun allowsOnlyOneQueuedRefreshUntilFrameArrives() {
        val gate = TerminalRefreshGate()

        assertTrue(gate.trySchedule())
        assertFalse(gate.trySchedule())
        assertFalse(gate.trySchedule())

        gate.onFrame()

        assertTrue(gate.trySchedule())
    }

    @Test
    fun cancelReleasesPendingRefresh() {
        val gate = TerminalRefreshGate()

        assertTrue(gate.trySchedule())
        gate.cancel()

        assertTrue(gate.trySchedule())
    }

    @Test
    fun concurrentOutputCallbacksQueueOnlyOneRefresh() {
        val gate = TerminalRefreshGate()
        val workers = 16
        val ready = CountDownLatch(workers)
        val start = CountDownLatch(1)
        val accepted = AtomicInteger(0)
        val executor = Executors.newFixedThreadPool(workers)

        try {
            repeat(workers) {
                executor.execute {
                    ready.countDown()
                    if (start.await(5, TimeUnit.SECONDS) && gate.trySchedule()) {
                        accepted.incrementAndGet()
                    }
                }
            }

            assertTrue("Workers did not become ready", ready.await(5, TimeUnit.SECONDS))
            start.countDown()
            executor.shutdown()
            assertTrue("Workers did not finish", executor.awaitTermination(5, TimeUnit.SECONDS))
            assertEquals(1, accepted.get())
        } finally {
            start.countDown()
            executor.shutdownNow()
        }
    }
}
