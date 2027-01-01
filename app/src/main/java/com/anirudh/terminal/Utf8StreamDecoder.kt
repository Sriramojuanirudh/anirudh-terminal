package com.anirudh.terminal

import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction

/**
 * Stateful UTF-8 decoder for PTY reads, where a multibyte character may be
 * split across two native read calls.
 *
 * Instances are intentionally single-reader-thread objects. Input and output
 * buffers are reused between reads to avoid allocating two buffers per PTY chunk.
 */
internal class Utf8StreamDecoder {
    private val decoder = Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPLACE)
        .onUnmappableCharacter(CodingErrorAction.REPLACE)
    private var input = ByteBuffer.allocate(INITIAL_BUFFER_SIZE)
    private var output = CharBuffer.allocate(INITIAL_BUFFER_SIZE + OUTPUT_PADDING)
    private val pending = ByteArray(MAX_PENDING_BYTES)
    private var pendingSize = 0

    fun decode(bytes: ByteArray, count: Int): String {
        require(count in 0..bytes.size)
        ensureCapacity(pendingSize + count)

        input.clear()
        input.put(pending, 0, pendingSize)
        input.put(bytes, 0, count)
        input.flip()
        output.clear()

        val result = decoder.decode(input, output, false)
        if (result.isError) result.throwException()

        pendingSize = input.remaining()
        check(pendingSize <= pending.size) { "UTF-8 decoder retained too many trailing bytes" }
        input.get(pending, 0, pendingSize)

        output.flip()
        return output.toString()
    }

    fun finish(): String {
        input.clear()
        input.put(pending, 0, pendingSize)
        input.flip()
        output.clear()

        val result = decoder.decode(input, output, true)
        if (result.isError) result.throwException()
        val flush = decoder.flush(output)
        if (flush.isError) flush.throwException()

        pendingSize = 0
        output.flip()
        return output.toString()
    }

    private fun ensureCapacity(requiredInputSize: Int) {
        if (input.capacity() >= requiredInputSize) return
        var capacity = input.capacity()
        while (capacity < requiredInputSize) capacity = capacity.coerceAtMost(Int.MAX_VALUE / 2) * 2
        input = ByteBuffer.allocate(capacity)
        output = CharBuffer.allocate(capacity + OUTPUT_PADDING)
    }

    private companion object {
        const val INITIAL_BUFFER_SIZE = 4096
        const val OUTPUT_PADDING = 4
        const val MAX_PENDING_BYTES = 4
    }
}
