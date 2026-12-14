package com.anirudh.terminal

import java.io.Closeable
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Owns one native PTY session. Call read, write, resize, signal and close from
 * Dispatchers.IO or another worker thread; these operations may block.
 *
 * Output is delivered as raw bytes so a terminal renderer can decode UTF-8 and
 * interpret ANSI/VT control sequences without corrupting split multibyte input.
 */
internal class PtySession private constructor(
    private val native: PtyNative,
    private val masterFd: Int
) : Closeable {
    private val closed = AtomicBoolean(false)

    fun read(buffer: ByteArray, timeoutMs: Int = 100): Int {
        checkOpen()
        val result = native.nativeRead(masterFd, buffer, timeoutMs)
        if (result < 0) throw IOException("PTY read failed (errno ${-result})")
        return result
    }

    fun write(bytes: ByteArray) {
        checkOpen()
        val result = native.nativeWrite(masterFd, bytes)
        if (result < 0) throw IOException("PTY write failed (errno ${-result})")
        if (result != bytes.size) throw IOException("PTY accepted only $result of ${bytes.size} bytes")
    }

    fun resize(rows: Int, columns: Int) {
        checkOpen()
        val result = native.nativeResize(masterFd, rows, columns)
        if (result != 0) throw IOException("PTY resize failed (errno ${-result})")
    }

    fun interrupt() {
        checkOpen()
        val result = native.nativeSignal(masterFd, 2) // SIGINT
        if (result != 0) throw IOException("PTY interrupt failed (errno ${-result})")
    }

    private fun checkOpen() {
        if (closed.get()) throw IOException("PTY session is closed")
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) {
            val result = native.nativeClose(masterFd)
            if (result != 0 && result != -9) {
                throw IOException("PTY close failed (errno ${-result})")
            }
        }
    }

    companion object {
        fun open(): PtySession {
            val bridge = PtyNative()
            val fd = bridge.nativeStart()
            if (fd < 0) throw IOException("Unable to start /system/bin/sh PTY (errno ${-fd})")
            return PtySession(bridge, fd)
        }
    }
}
