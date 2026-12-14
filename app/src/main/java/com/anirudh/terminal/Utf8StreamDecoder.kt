package com.anirudh.terminal

import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction

/**
 * Stateful UTF-8 decoder for PTY reads, where a multibyte character may be
 * split across two native read calls.
 */
internal class Utf8StreamDecoder {
    private val decoder = Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPLACE)
        .onUnmappableCharacter(CodingErrorAction.REPLACE)
    private var pending = ByteArray(0)

    fun decode(bytes: ByteArray, count: Int): String {
        require(count in 0..bytes.size)
        val combined = ByteArray(pending.size + count)
        pending.copyInto(combined)
        bytes.copyInto(combined, destinationOffset = pending.size, endIndex = count)

        val input = ByteBuffer.wrap(combined)
        val output = CharBuffer.allocate(combined.size + 2)
        val result = decoder.decode(input, output, false)
        if (result.isError) result.throwException()

        pending = combined.copyOfRange(input.position(), input.limit())
        output.flip()
        return output.toString()
    }

    fun finish(): String {
        val input = ByteBuffer.wrap(pending)
        val output = CharBuffer.allocate(pending.size + 2)
        val result = decoder.decode(input, output, true)
        if (result.isError) result.throwException()
        val flush = decoder.flush(output)
        if (flush.isError) flush.throwException()
        pending = ByteArray(0)
        output.flip()
        return output.toString()
    }
}
