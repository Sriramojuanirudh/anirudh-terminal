package com.anirudh.terminal

import android.os.SystemClock
import android.util.Log
import java.util.Locale

/**
 * Debug-only local timing for workspace navigation. It records no user data and
 * sends nothing off-device. The measurement ends after the first Compose frame
 * following the selected workspace's composition.
 */
internal object WorkspacePerformanceDiagnostics {
    private const val TAG = "WorkspacePerf"

    @Volatile private var startedAtNanos: Long = 0L
    @Volatile private var fromTab: Int = -1
    @Volatile private var targetTab: Int = -1

    fun beginTabSwitch(from: Int, to: Int) {
        if (!BuildConfig.DEBUG || from == to) return
        synchronized(this) {
            fromTab = from
            targetTab = to
            startedAtNanos = SystemClock.elapsedRealtimeNanos()
        }
    }

    suspend fun finishAfterNextFrame(tab: Int) {
        if (!BuildConfig.DEBUG) return
        androidx.compose.runtime.withFrameNanos { }
        val result = synchronized(this) {
            if (startedAtNanos == 0L || targetTab != tab) null
            else {
                val elapsedMillis =
                    (SystemClock.elapsedRealtimeNanos() - startedAtNanos) / 1_000_000.0
                val from = fromTab
                startedAtNanos = 0L
                fromTab = -1
                targetTab = -1
                Triple(from, tab, elapsedMillis)
            }
        } ?: return

        val elapsedText = String.format(Locale.US, "%.2f", result.third)
        Log.i(
            TAG,
            "Workspace ${label(result.first)} -> ${label(result.second)} first-frame=${elapsedText}ms"
        )
    }

    private fun label(tab: Int): String = when (tab) {
        0 -> "Terminal"
        1 -> "Learn"
        2 -> "Projects"
        3 -> "Lab"
        4 -> "Enterprise"
        5 -> "Design"
        else -> "Unknown"
    }
}
