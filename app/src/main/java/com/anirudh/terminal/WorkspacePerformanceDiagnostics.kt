package com.anirudh.terminal

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.SystemClock
import android.os.Debug
import android.util.Log
import java.util.Locale

/**
 * Local timing for workspace navigation. Runs only in debuggable app builds,
 * records no user data and sends nothing off-device.
 */
internal object WorkspacePerformanceDiagnostics {
    private const val TAG = "WorkspacePerf"

    @Volatile private var startedAtNanos: Long = 0L
    @Volatile private var fromTab: Int = -1
    @Volatile private var targetTab: Int = -1

    private fun isEnabled(context: Context): Boolean =
        context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    fun beginTabSwitch(context: Context, from: Int, to: Int) {
        if (!isEnabled(context) || from == to) return
        synchronized(this) {
            fromTab = from
            targetTab = to
            startedAtNanos = SystemClock.elapsedRealtimeNanos()
        }
    }

    suspend fun finishAfterNextFrame(context: Context, tab: Int) {
        if (!isEnabled(context)) return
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
        val pssKb = Debug.getPss()
        val runtime = Runtime.getRuntime()
        val javaHeapUsedKb = (runtime.totalMemory() - runtime.freeMemory()) / 1024L
        Log.i(
            TAG,
            "Workspace ${label(result.first)} -> ${label(result.second)} " +
                "first-frame=${elapsedText}ms pss=${pssKb}KB javaHeap=${javaHeapUsedKb}KB"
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
