package com.anirudh.terminal

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Small, platform-independent guards for terminal session recovery.
 * A single start may be in flight, and callbacks from replaced sessions are ignored.
 */
internal class TerminalSessionRecoveryGuard {
    private val startPending = AtomicBoolean(false)

    fun tryBeginStart(): Boolean = startPending.compareAndSet(false, true)

    fun finishStart() {
        startPending.set(false)
    }

    fun isCurrentSession(current: Any?, callbackSession: Any): Boolean =
        current === callbackSession
}
