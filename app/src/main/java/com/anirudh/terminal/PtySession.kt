package com.anirudh.terminal

import java.io.Closeable
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Owns one native PTY session. Call read, write, resize, signal and close from
 * Dispatchers.IO or another worker thread; these operations may block.
 *
 * Output is delivered as raw bytes; callers should use a stateful UTF-8 decoder
 * because a multibyte character may span multiple reads.
 */
internal class PtySession private constructor(
    private val native: PtyNative,
    private val sessionHandle: Int
) : Closeable {
    private val closed = AtomicBoolean(false)

    fun read(buffer: ByteArray, timeoutMs: Int = 100): Int {
        checkOpen()
        val result = native.nativeRead(sessionHandle, buffer, timeoutMs)
        if (result < 0) throw IOException("PTY read failed (errno ${-result})")
        return result
    }

    fun write(bytes: ByteArray) {
        checkOpen()
        val result = native.nativeWrite(sessionHandle, bytes)
        if (result < 0) throw IOException("PTY write failed (errno ${-result})")
        if (result != bytes.size) throw IOException("PTY accepted only $result of ${bytes.size} bytes")
    }

    fun resize(rows: Int, columns: Int) {
        checkOpen()
        val result = native.nativeResize(sessionHandle, rows, columns)
        if (result != 0) throw IOException("PTY resize failed (errno ${-result})")
    }

    fun interrupt() {
        // ETX lets the PTY line discipline signal its current foreground process group.
        write(byteArrayOf(3))
    }

    private fun checkOpen() {
        if (closed.get()) throw IOException("PTY session is closed")
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) {
            val result = native.nativeClose(sessionHandle)
            if (result != 0 && result != -9) {
                throw IOException("PTY close failed (errno ${-result})")
            }
        }
    }

    companion object {
        fun open(): PtySession {
            val bridge = PtyNative()
            val handle = bridge.nativeStart()
            if (handle < 0) throw IOException("Unable to start /system/bin/sh PTY (errno ${-handle})")
            return PtySession(bridge, handle)
        }
    }
}
