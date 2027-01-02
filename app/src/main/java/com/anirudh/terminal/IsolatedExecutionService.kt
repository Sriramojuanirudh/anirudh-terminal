package com.anirudh.terminal

import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Process
import android.os.RemoteException
import android.os.IBinder

/**
 * Minimal isolated-process handshake.
 *
 * This service intentionally exposes no command-execution method. It proves that Android
 * launched a distinct isolated UID and reports the deliberately disabled execution state.
 * Project files, runtime payloads and a constrained broker are separate follow-up work.
 */
class IsolatedExecutionService : Service() {
    private val incomingHandler = Handler(Looper.getMainLooper()) { message ->
        when (message.what) {
            SandboxIpcProtocol.MESSAGE_PROBE -> {
                val isolatedUid = Process.myUid()
                val applicationUid = applicationInfo.uid
                val response = Message.obtain(null, SandboxIpcProtocol.MESSAGE_PROBE_RESULT).apply {
                    data = Bundle().apply {
                        putInt(SandboxIpcProtocol.KEY_PROTOCOL_VERSION, SandboxIpcProtocol.VERSION)
                        putBoolean(SandboxIpcProtocol.KEY_ISOLATED_UID, isolatedUid != applicationUid)
                        putBoolean(SandboxIpcProtocol.KEY_EXECUTION_ENABLED, false)
                        putBoolean(SandboxIpcProtocol.KEY_DIRECT_NETWORK_ENABLED, false)
                        putBoolean(SandboxIpcProtocol.KEY_FILE_BROKER_ENABLED, false)
                    }
                }
                try {
                    message.replyTo?.send(response)
                } catch (_: RemoteException) {
                    // The caller may have disconnected; no work has been started.
                }
                true
            }
            else -> true // Reject unknown messages; never interpret them as commands.
        }
    }

    private val messenger: Messenger by lazy { Messenger(incomingHandler) }

    override fun onBind(intent: Intent?): IBinder = messenger.binder
}

internal object SandboxIpcProtocol {
    const val VERSION = 1
    const val MESSAGE_PROBE = 1
    const val MESSAGE_PROBE_RESULT = 2
    const val KEY_PROTOCOL_VERSION = "protocol_version"
    const val KEY_ISOLATED_UID = "isolated_uid"
    const val KEY_EXECUTION_ENABLED = "execution_enabled"
    const val KEY_DIRECT_NETWORK_ENABLED = "direct_network_enabled"
    const val KEY_FILE_BROKER_ENABLED = "file_broker_enabled"
}
