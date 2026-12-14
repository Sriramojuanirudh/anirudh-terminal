package com.anirudh.terminal

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.termux.terminal.TerminalSession
import com.termux.terminal.TerminalSessionClient
import com.termux.view.TerminalView
import com.termux.view.TerminalViewClient
import java.nio.charset.StandardCharsets

/**
 * Owns the terminal process across Activity recreation and adapts Termux's
 * Apache-2.0 terminal engine to this app's UI and lifecycle.
 */
internal class TermuxTerminalViewModel(application: Application) : AndroidViewModel(application) {
    var status by mutableStateOf("STARTING")
        private set
    var title by mutableStateOf("ANIRUDH TERMINAL")
        private set

    private var terminalView: TerminalView? = null
    private val clipboard = application.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    private val inputMethodManager =
        application.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager

    private val sessionClient = object : TerminalSessionClient {
        override fun onTextChanged(changedSession: TerminalSession) {
            terminalView?.onScreenUpdated()
        }

        override fun onTitleChanged(changedSession: TerminalSession) {
            title = changedSession.getTitle() ?: "ANIRUDH TERMINAL"
        }

        override fun onSessionFinished(finishedSession: TerminalSession) {
            status = "EXITED"
        }

        override fun onCopyTextToClipboard(session: TerminalSession, text: String) {
            clipboard.setPrimaryClip(ClipData.newPlainText("Terminal", text))
        }

        override fun onPasteTextFromClipboard(session: TerminalSession?) {
            val clip = clipboard.primaryClip ?: return
            if (clip.itemCount < 1 || session == null) return
            val text = clip.getItemAt(0).coerceToText(application).toString()
            val bytes = text.toByteArray(StandardCharsets.UTF_8)
            session.write(bytes, 0, bytes.size)
        }

        override fun onBell(session: TerminalSession) = Unit

        override fun onColorsChanged(session: TerminalSession) {
            terminalView?.invalidate()
        }

        override fun onTerminalCursorStateChange(state: Boolean) {
            terminalView?.setTerminalCursorBlinkerState(state, true)
        }

        override fun setTerminalShellPid(session: TerminalSession, pid: Int) {
            status = if (pid > 0) "CONNECTED" else "EXITED"
        }

        override fun getTerminalCursorStyle(): Int? = null

        override fun logError(tag: String, message: String) {
            Log.e(tag, message)
        }

        override fun logWarn(tag: String, message: String) {
            Log.w(tag, message)
        }

        override fun logInfo(tag: String, message: String) {
            Log.i(tag, message)
        }

        override fun logDebug(tag: String, message: String) {
            Log.d(tag, message)
        }

        override fun logVerbose(tag: String, message: String) {
            Log.v(tag, message)
        }

        override fun logStackTraceWithMessage(tag: String, message: String, e: Exception) {
            Log.e(tag, message, e)
        }

        override fun logStackTrace(tag: String, e: Exception) {
            Log.e(tag, e.message, e)
        }

        override fun hasLogLevelDebug(): Boolean = false
        override fun hasLogLevelVerbose(): Boolean = false
    }

    val session = TerminalSession(
        "/system/bin/sh",
        application.filesDir.absolutePath,
        arrayOf("-i"),
        arrayOf(
            "TERM=xterm-256color",
            "COLORTERM=truecolor",
            "HOME=${application.filesDir.absolutePath}",
            "PATH=/system/bin:/system/xbin"
        ),
        2000,
        sessionClient
    )

    val viewClient = object : TerminalViewClient {
        override fun onScale(scale: Float): Float = scale.coerceIn(0.75f, 2.5f)

        override fun onSingleTapUp(e: MotionEvent) {
            terminalView?.let { view ->
                view.requestFocus()
                inputMethodManager.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
            }
        }

        override fun shouldBackButtonBeMappedToEscape(): Boolean = false
        override fun shouldEnforceCharBasedInput(): Boolean = true
        override fun shouldUseCtrlSpaceWorkaround(): Boolean = false
        override fun isTerminalViewSelected(): Boolean = true
        override fun copyModeChanged(copyMode: Boolean) = Unit
        override fun onKeyDown(keyCode: Int, e: KeyEvent, session: TerminalSession): Boolean = false
        override fun onKeyUp(keyCode: Int, e: KeyEvent): Boolean = false
        override fun onLongPress(event: MotionEvent): Boolean = false
        override fun readControlKey(): Boolean = false
        override fun readAltKey(): Boolean = false
        override fun readShiftKey(): Boolean = false
        override fun readFnKey(): Boolean = false
        override fun onCodePoint(codePoint: Int, ctrlDown: Boolean, session: TerminalSession): Boolean = false

        override fun onEmulatorSet() {
            terminalView?.setTerminalCursorBlinkerRate(600)
            terminalView?.setTerminalCursorBlinkerState(true, true)
        }

        override fun logError(tag: String, message: String) {
            Log.e(tag, message)
        }

        override fun logWarn(tag: String, message: String) {
            Log.w(tag, message)
        }

        override fun logInfo(tag: String, message: String) {
            Log.i(tag, message)
        }

        override fun logDebug(tag: String, message: String) {
            Log.d(tag, message)
        }

        override fun logVerbose(tag: String, message: String) {
            Log.v(tag, message)
        }

        override fun logStackTraceWithMessage(tag: String, message: String, e: Exception) {
            Log.e(tag, message, e)
        }

        override fun logStackTrace(tag: String, e: Exception) {
            Log.e(tag, e.message, e)
        }
    }

    fun attach(view: TerminalView) {
        if (terminalView === view) return
        terminalView = view
        view.setTerminalViewClient(viewClient)
        view.setTextSize(12)
        view.setTypeface(Typeface.MONOSPACE)
        view.isFocusable = true
        view.isFocusableInTouchMode = true
        if (view.mTermSession !== session) view.attachSession(session)
    }

    fun detach(view: TerminalView) {
        if (terminalView === view) terminalView = null
    }

    fun send(bytes: ByteArray) {
        if (session.getPid() <= 0 || !session.isRunning()) return
        session.write(bytes, 0, bytes.size)
    }

    override fun onCleared() {
        session.finishIfRunning()
        terminalView = null
        super.onCleared()
    }
}
