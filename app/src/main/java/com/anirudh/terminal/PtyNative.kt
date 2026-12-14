package com.anirudh.terminal

/**
 * Thin JNI boundary for a local, unprivileged /system/bin/sh PTY.
 *
 * All blocking reads and writes must run on a worker thread, never the UI thread.
 * The returned descriptor is an opaque session handle and must be closed exactly once.
 */
internal class PtyNative {
    companion object {
        init {
            System.loadLibrary("anirudh_pty")
        }
    }

    external fun nativeStart(): Int
    external fun nativeRead(fd: Int, output: ByteArray, timeoutMs: Int): Int
    external fun nativeWrite(fd: Int, input: ByteArray): Int
    external fun nativeResize(fd: Int, rows: Int, columns: Int): Int
    external fun nativeSignal(fd: Int, signal: Int): Int
    external fun nativeClose(fd: Int): Int
}
