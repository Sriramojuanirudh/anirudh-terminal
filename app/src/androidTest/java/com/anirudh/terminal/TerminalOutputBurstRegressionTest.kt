package com.anirudh.terminal

import android.content.Context
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.termux.terminal.TerminalSession
import com.termux.terminal.TerminalSessionClient
import java.nio.charset.StandardCharsets
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies that a rapid burst of shell output remains intact in the terminal
 * emulator transcript. Redraw coalescing must never discard PTY output.
 */
@RunWith(AndroidJUnit4::class)
class TerminalOutputBurstRegressionTest {
    @Test
    fun rapidOutputBurstPreservesBeginningAndEndOfTranscript() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shellReady = CountDownLatch(1)
        val readyOutput = CountDownLatch(1)
        val outputReady = CountDownLatch(1)
        val processExited = CountDownLatch(1)
        val transcript = AtomicReference("")
        val readyMarker = "ANIRUDH_SHELL_READY"
        val finalMarker = "ANIRUDH_BURST_080"

        val client = object : TerminalSessionClient {
            override fun onTextChanged(changedSession: TerminalSession) {
                val current = changedSession.getEmulator()?.getScreen()?.getTranscriptText().orEmpty()
                transcript.set(current)
                if (current.isNotBlank()) shellReady.countDown()
                if (current.contains(readyMarker)) readyOutput.countDown()
                if (current.contains(finalMarker)) outputReady.countDown()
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
                300,
                client
            )
            sessionRef.set(session)
            session.updateSize(100, 30)
        }
        val session = sessionRef.get()

        try {
            assertTrue("Shell process did not start", session.getPid() > 0)
            assertTrue(
                "Interactive shell did not become ready",
                shellReady.await(15, TimeUnit.SECONDS)
            )

            // Disable echo and wait for a real shell-generated marker before the burst.
            val noEcho = "stty -echo\n".toByteArray(StandardCharsets.UTF_8)
            session.write(noEcho, 0, noEcho.size)
            SystemClock.sleep(150)

            val readyCommand = "printf 'ANIRUDH_SHELL_READY\\n'\n".toByteArray(StandardCharsets.UTF_8)
            session.write(readyCommand, 0, readyCommand.size)
            assertTrue(
                "Shell did not execute the readiness command; transcript=${transcript.get()}",
                readyOutput.await(10, TimeUnit.SECONDS)
            )

            val format = (1..80).joinToString(separator = "") { "ANIRUDH_BURST_%03d\\n".format(it) }
            val command = "printf '$format'\n"
            val bytes = command.toByteArray(StandardCharsets.UTF_8)
            session.write(bytes, 0, bytes.size)

            assertTrue(
                "Output burst did not complete; transcript=${transcript.get()}; running=${session.isRunning()}",
                outputReady.await(20, TimeUnit.SECONDS)
            )

            val result = transcript.get()
            assertTrue("First burst marker missing; transcript=${result}", result.contains("ANIRUDH_BURST_001"))
            assertTrue("Final burst marker missing; transcript=${result}", result.contains(finalMarker))
        } finally {
            if (session.getPid() > 0 && session.isRunning()) {
                session.finishIfRunning()
                assertTrue("Burst-test shell did not exit cleanly", processExited.await(8, TimeUnit.SECONDS))
            }
        }
    }
}
