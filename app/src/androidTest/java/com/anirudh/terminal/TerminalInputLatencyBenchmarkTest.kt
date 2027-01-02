package com.anirudh.terminal

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.termux.terminal.TerminalSession
import com.termux.terminal.TerminalSessionClient
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Measures the Termux PTY write-to-render-buffer round trip on the test device.
 *
 * This deliberately reports timings instead of enforcing a device-specific
 * latency threshold. It is a baseline for comparisons, not a flaky pass/fail
 * performance gate. It does not include Android IME composition latency.
 */
@RunWith(AndroidJUnit4::class)
class TerminalInputLatencyBenchmarkTest {
    @Test
    fun recordsWarmTerminalInputRoundTripLatency() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shellReady = CountDownLatch(1)
        val processExited = CountDownLatch(1)
        val expectedOutput = AtomicReference<String?>(null)
        val expectedOutputLatch = AtomicReference<CountDownLatch?>(null)
        val latestTranscript = AtomicReference("")
        val client = object : TerminalSessionClient {
            override fun onTextChanged(changedSession: TerminalSession) {
                val transcript = changedSession.getEmulator()?.getScreen()?.getTranscriptText().orEmpty()
                latestTranscript.set(transcript)
                if (transcript.isNotBlank()) shellReady.countDown()
                val marker = expectedOutput.get()
                if (marker != null && transcript.contains(marker)) {
                    expectedOutputLatch.get()?.countDown()
                }
            }

            override fun onTitleChanged(changedSession: TerminalSession) = Unit
            override fun onSessionFinished(finishedSession: TerminalSession) { processExited.countDown() }
            override fun onCopyTextToClipboard(session: TerminalSession, text: String) = Unit
            override fun onPasteTextFromClipboard(session: TerminalSession) = Unit
            override fun onBell(session: TerminalSession) = Unit
            override fun onColorsChanged(session: TerminalSession) = Unit
            override fun onTerminalCursorStateChange(state: Boolean) = Unit
            override fun getTerminalCursorStyle(): Int? = null
            override fun logError(tag: String, message: String) = Unit
            override fun logWarn(tag: String, message: String) = Unit
            override fun logInfo(tag: String, message: String) = Unit
            override fun logDebug(tag: String, message: String) = Unit
            override fun logVerbose(tag: String, message: String) = Unit
            override fun logStackTraceWithMessage(tag: String, message: String, e: Exception) = Unit
            override fun logStackTrace(tag: String, e: Exception) = Unit
        }

        val sessionRef = AtomicReference<TerminalSession>()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val home = context.filesDir.absolutePath
            val session = TerminalSession(
                "/system/bin/sh",
                home,
                arrayOf("-i"),
                arrayOf(
                    "TERM=xterm-256color",
                    "COLORTERM=truecolor",
                    "HOME=$home",
                    "PATH=/system/bin:/system/xbin"
                ),
                200,
                client
            )
            sessionRef.set(session)
            session.updateSize(100, 30)
        }
        val session = sessionRef.get()
        val samplesMs = mutableListOf<Double>()

        try {
            assertTrue("Shell process did not start", session.getPid() > 0)
            assertTrue(
                "Interactive shell did not become ready; transcript=${latestTranscript.get()}",
                shellReady.await(15, TimeUnit.SECONDS)
            )

            // Disable terminal input echo so the command text cannot be mistaken
            // for its output. All subsequent marker checks use plain ASCII.
            val noEcho = "stty -echo\\n".toByteArray(StandardCharsets.UTF_8)
            session.write(noEcho, 0, noEcho.size)
            SystemClock.sleep(150)

            // One warm-up sample excludes most one-time shell startup effects.
            for (sample in 0..6) {
                val marker = "ANIRUDH_LATENCY_${sample}_${System.nanoTime()}"
                val latch = CountDownLatch(1)
                expectedOutput.set(marker)
                expectedOutputLatch.set(latch)

                val command = "printf '%s\\n' '${marker}'\\n"
                val bytes = command.toByteArray(StandardCharsets.UTF_8)
                val startedAt = SystemClock.elapsedRealtimeNanos()
                session.write(bytes, 0, bytes.size)

                assertTrue(
                    "Timed out waiting for PTY output on sample $sample; transcript=${latestTranscript.get()}",
                    latch.await(15, TimeUnit.SECONDS)
                )
                val elapsedMs = (SystemClock.elapsedRealtimeNanos() - startedAt) / 1_000_000.0
                if (sample > 0) samplesMs += elapsedMs
            }

            val sorted = samplesMs.sorted()
            val median = (sorted[2] + sorted[3]) / 2.0
            val p95 = sorted.last()
            Log.i(
                "TerminalInputLatency",
                "samples=${samplesMs.size}, medianMs=${"%.2f".format(Locale.US, median)}, " +
                    "p95Ms=${"%.2f".format(Locale.US, p95)}, valuesMs=${sorted.joinToString { "%.2f".format(Locale.US, it) }}"
            )
        } finally {
            expectedOutput.set(null)
            expectedOutputLatch.set(null)
            if (session.getPid() > 0 && session.isRunning()) {
                session.finishIfRunning()
                assertTrue("Benchmark shell did not exit cleanly", processExited.await(5, TimeUnit.SECONDS))
            }
        }
    }
}
