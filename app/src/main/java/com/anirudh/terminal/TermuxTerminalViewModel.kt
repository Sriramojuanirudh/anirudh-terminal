package com.anirudh.terminal

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.view.Choreographer
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.termux.terminal.TerminalSession
import com.termux.terminal.TerminalSessionClient
import com.termux.view.TerminalView
import com.termux.view.TerminalViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

private const val MIN_TERMINAL_FONT_SIZE = 8
private const val MAX_TERMINAL_FONT_SIZE = 32
private const val DEFAULT_TERMINAL_FONT_SIZE = 14

/**
 * Owns the terminal session. Filesystem setup and native shell startup run away from
 * the main thread so the Compose workspace can render while the shell is starting.
 */
internal class TermuxTerminalViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = application.getSharedPreferences("terminal_preferences", Context.MODE_PRIVATE)
    private val workspaceDirectory = File(application.filesDir, "projects")
    private val clipboard = application.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    private val inputMethodManager =
        application.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    private val mainHandler = Handler(Looper.getMainLooper())

    var status by mutableStateOf("STARTING")
        private set
    var title by mutableStateOf("ANIRUDH TERMINAL")
        private set
    var fontSize by mutableStateOf(
        preferences.getInt("font_size", DEFAULT_TERMINAL_FONT_SIZE)
            .coerceIn(MIN_TERMINAL_FONT_SIZE, MAX_TERMINAL_FONT_SIZE)
    )
        private set

    @Volatile private var session: TerminalSession? = null
    private var terminalView: TerminalView? = null
    @Volatile private var shuttingDown = false
    @Volatile private var restoreInProgress = false
    @Volatile private var restoreGeneration = 0L
    @Volatile private var restartAfterRestore = false
    @Volatile private var sessionBeingStoppedForRestore: TerminalSession? = null
    @Volatile private var terminalVisible = true
    private val refreshGate = TerminalRefreshGate()
    private val terminalFrameCallback = Choreographer.FrameCallback {
        refreshGate.onFrame()
        if (!shuttingDown && !restoreInProgress && terminalVisible) terminalView?.onScreenUpdated()
    }
    private val connectedNotified = AtomicBoolean(false)
    private val recoveryGuard = TerminalSessionRecoveryGuard()

    fun setTerminalVisible(visible: Boolean) {
        terminalVisible = visible
        if (visible) scheduleTerminalRefresh()
    }

    /**
     * TerminalSession may report several buffer changes before the next display frame.
     * Keep the emulator buffer updates synchronous in the library, but request at most
     * one TerminalView refresh per frame so bursts do not queue redundant redraws.
     */
    private fun scheduleTerminalRefresh() {
        if (!terminalVisible || shuttingDown || restoreInProgress || !refreshGate.trySchedule()) return
        val requestFrame = {
            if (shuttingDown) {
                refreshGate.cancel()
            } else {
                Choreographer.getInstance().postFrameCallback(terminalFrameCallback)
            }
        }
        // Session callbacks can arrive off-main. The atomic gate ensures only one
        // main-queue hop is pending for a burst of output.
        if (Looper.myLooper() == Looper.getMainLooper()) requestFrame()
        else mainHandler.post { requestFrame() }
    }

    private val sessionClient = object : TerminalSessionClient {
        override fun onTextChanged(changedSession: TerminalSession) {
            if (shuttingDown || restoreInProgress || !recoveryGuard.isCurrentSession(session, changedSession)) return
            if (changedSession.getPid() > 0 && connectedNotified.compareAndSet(false, true)) {
                // Publish the one-time connection state change on main, not every output chunk.
                mainHandler.post {
                    if (!shuttingDown && !restoreInProgress && recoveryGuard.isCurrentSession(session, changedSession)) {
                        status = "CONNECTED"
                    }
                }
            }
            // The atomic frame gate coalesces output bursts before they enter the main queue.
            scheduleTerminalRefresh()
        }
        override fun onTitleChanged(changedSession: TerminalSession) {
            val newTitle = changedSession.getTitle() ?: "ANIRUDH TERMINAL"
            mainHandler.post {
                if (!shuttingDown && !restoreInProgress && recoveryGuard.isCurrentSession(session, changedSession)) {
                    title = newTitle
                }
            }
        }
        override fun onSessionFinished(finishedSession: TerminalSession) {
            mainHandler.post {
                if (!shuttingDown && !restoreInProgress && recoveryGuard.isCurrentSession(session, finishedSession)) {
                    session = null
                    status = "EXITED"
                }
            }
        }
        override fun onCopyTextToClipboard(session: TerminalSession, text: String) {
            mainHandler.post {
                if (!shuttingDown && !restoreInProgress && recoveryGuard.isCurrentSession(this@TermuxTerminalViewModel.session, session)) {
                    clipboard.setPrimaryClip(ClipData.newPlainText("Terminal", text))
                }
            }
        }
        override fun onPasteTextFromClipboard(session: TerminalSession) {
            mainHandler.post {
                if (shuttingDown || restoreInProgress || !recoveryGuard.isCurrentSession(this@TermuxTerminalViewModel.session, session)) return@post
                val clip = clipboard.primaryClip ?: return@post
                if (clip.itemCount < 1) return@post
                val bytes = clip.getItemAt(0).coerceToText(application).toString()
                    .toByteArray(StandardCharsets.UTF_8)
                session.write(bytes, 0, bytes.size)
            }
        }
        override fun onBell(session: TerminalSession) = Unit
        override fun onColorsChanged(changedSession: TerminalSession) {
            mainHandler.post {
                if (!shuttingDown && !restoreInProgress && recoveryGuard.isCurrentSession(session, changedSession)) {
                    scheduleTerminalRefresh()
                }
            }
        }
        override fun onTerminalCursorStateChange(state: Boolean) {
            mainHandler.post { if (!shuttingDown && !restoreInProgress) terminalView?.setTerminalCursorBlinkerState(state, true) }
        }
        override fun getTerminalCursorStyle(): Int? = null
        override fun logError(tag: String, message: String) { Log.e(tag, message) }
        override fun logWarn(tag: String, message: String) { Log.w(tag, message) }
        override fun logInfo(tag: String, message: String) { Log.i(tag, message) }
        override fun logDebug(tag: String, message: String) { Log.d(tag, message) }
        override fun logVerbose(tag: String, message: String) { Log.v(tag, message) }
        override fun logStackTraceWithMessage(tag: String, message: String, e: Exception) {
            Log.e(tag, message, e)
        }
        override fun logStackTrace(tag: String, e: Exception) { Log.e(tag, e.message, e) }
    }

    private val viewClient = object : TerminalViewClient {
        // The library reports pinch scale but leaves font-size changes to its host app.
        override fun onScale(scale: Float): Float {
            if (scale < 0.90f || scale > 1.10f) {
                updateFontSize(fontSize + if (scale > 1f) 1 else -1)
                return 1f
            }
            return scale
        }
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
            mainHandler.post {
                if (!shuttingDown && !restoreInProgress) {
                    status = "CONNECTED"
                    terminalView?.setTerminalCursorBlinkerRate(600)
                    terminalView?.setTerminalCursorBlinkerState(true, true)
                }
            }
        }
        override fun logError(tag: String, message: String) { Log.e(tag, message) }
        override fun logWarn(tag: String, message: String) { Log.w(tag, message) }
        override fun logInfo(tag: String, message: String) { Log.i(tag, message) }
        override fun logDebug(tag: String, message: String) { Log.d(tag, message) }
        override fun logVerbose(tag: String, message: String) { Log.v(tag, message) }
        override fun logStackTraceWithMessage(tag: String, message: String, e: Exception) {
            Log.e(tag, message, e)
        }
        override fun logStackTrace(tag: String, e: Exception) { Log.e(tag, e.message, e) }
    }

    init {
        startSession()
    }

    /**
     * Starts a fresh local shell without blocking the UI. The atomic guard prevents
     * repeated taps or lifecycle callbacks from creating overlapping sessions.
     */
    fun restartSession() {
        if (shuttingDown || restoreInProgress) return
        val activeSession = session
        if (activeSession != null && activeSession.getPid() > 0 && activeSession.isRunning()) return
        session = null
        startSession()
    }

    private fun startSession() {
        if (shuttingDown || restoreInProgress || !recoveryGuard.tryBeginStart()) return
        val startGeneration = restoreGeneration
        status = "STARTING"
        connectedNotified.set(false)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val environment = TerminalEnvironment(
                    homeDirectory = getApplication<Application>().filesDir,
                    workspaceDirectory = workspaceDirectory,
                    cacheDirectory = getApplication<Application>().cacheDir
                ).create()
                val newSession = TerminalSession(
                    "/system/bin/sh",
                    workspaceDirectory.absolutePath,
                    arrayOf("-i"),
                    environment,
                    2000,
                    sessionClient
                )
                withContext(NonCancellable + Dispatchers.Main.immediate) {
                    if (shuttingDown || restoreInProgress || startGeneration != restoreGeneration) {
                        if (newSession.getPid() > 0 && newSession.isRunning()) newSession.finishIfRunning()
                    } else if (newSession.getPid() > 0 && newSession.isRunning()) {
                        session = newSession
                        terminalView?.let { view ->
                            if (view.mTermSession !== newSession) view.attachSession(newSession)
                        }
                        status = "CONNECTED"
                    } else {
                        status = "START FAILED"
                    }
                }
            } catch (error: Exception) {
                Log.e("AnirudhTerminal", "Terminal startup failed", error)
                withContext(NonCancellable + Dispatchers.Main.immediate) {
                    if (!shuttingDown && !restoreInProgress && startGeneration == restoreGeneration) status = "START FAILED"
                }
            } finally {
                recoveryGuard.finishStart()
                if (restartAfterRestore && !shuttingDown && !restoreInProgress) {
                    restartAfterRestore = false
                    mainHandler.post { restartSession() }
                }
            }
        }
    }

    fun beginRestore() {
        if (shuttingDown) return
        restoreInProgress = true
        restoreGeneration++
        terminalVisible = false
        val activeSession = session
        session = null
        sessionBeingStoppedForRestore = activeSession
        status = "RESTORE IN PROGRESS"
        if (activeSession != null && activeSession.getPid() > 0 && activeSession.isRunning()) {
            activeSession.finishIfRunning()
        }
    }

    fun awaitRestoreStop(timeoutMillis: Long = 5_000L): Boolean {
        val stoppingSession = sessionBeingStoppedForRestore ?: return true
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (stoppingSession.isRunning() && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(50L)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                return false
            }
        }
        val stopped = !stoppingSession.isRunning()
        if (stopped) sessionBeingStoppedForRestore = null
        return stopped
    }

    fun finishRestore() {
        if (shuttingDown) return
        fontSize = preferences.getInt("font_size", DEFAULT_TERMINAL_FONT_SIZE)
            .coerceIn(MIN_TERMINAL_FONT_SIZE, MAX_TERMINAL_FONT_SIZE)
        terminalView?.setTextSize(fontSize)
        sessionBeingStoppedForRestore = null
        restoreInProgress = false
        restartAfterRestore = true
        restartSession()
    }

    fun increaseFontSize() = updateFontSize(fontSize + 1)
    fun decreaseFontSize() = updateFontSize(fontSize - 1)
    fun resetFontSize() = updateFontSize(DEFAULT_TERMINAL_FONT_SIZE)

    private fun updateFontSize(requestedSize: Int) {
        if (restoreInProgress) return
        val newSize = requestedSize.coerceIn(MIN_TERMINAL_FONT_SIZE, MAX_TERMINAL_FONT_SIZE)
        if (newSize == fontSize) return
        fontSize = newSize
        preferences.edit().putInt("font_size", newSize).apply()
        terminalView?.setTextSize(newSize)
    }

    fun attach(view: TerminalView) {
        if (terminalView !== view) {
            terminalView = view
            view.setTerminalViewClient(viewClient)
            view.setTextSize(fontSize)
            view.setTypeface(Typeface.MONOSPACE)
            view.isFocusable = true
            view.isFocusableInTouchMode = true
        }
        session?.let { activeSession ->
            if (view.mTermSession !== activeSession) view.attachSession(activeSession)
        }
    }

    fun detach(view: TerminalView) {
        if (terminalView === view) terminalView = null
    }

    fun send(bytes: ByteArray) {
        if (restoreInProgress || shuttingDown) return
        val activeSession = session ?: return
        if (activeSession.getPid() <= 0 || !activeSession.isRunning()) return
        activeSession.write(bytes, 0, bytes.size)
    }

    override fun onCleared() {
        shuttingDown = true
        Choreographer.getInstance().removeFrameCallback(terminalFrameCallback)
        refreshGate.cancel()
        val activeSession = session
        session = null
        if (activeSession != null && activeSession.getPid() > 0 && activeSession.isRunning()) {
            activeSession.finishIfRunning()
        }
        terminalView = null
        super.onCleared()
    }
}
