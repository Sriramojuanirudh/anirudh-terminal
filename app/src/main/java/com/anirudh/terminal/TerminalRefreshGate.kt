package com.anirudh.terminal

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Allows one terminal view refresh request to be queued until the display frame
 * consumes it. Safe to call from terminal callback threads.
 */
internal class TerminalRefreshGate {
    private val pending = AtomicBoolean(false)

    fun trySchedule(): Boolean = pending.compareAndSet(false, true)

    fun onFrame() {
        pending.set(false)
    }

    fun cancel() {
        pending.set(false)
    }
}
