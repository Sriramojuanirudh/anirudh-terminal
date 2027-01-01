package com.anirudh.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class Utf8StreamDecoderTest {
    @Test
    fun preservesMultibyteCharactersSplitAcrossReads() {
        val decoder = Utf8StreamDecoder()
        val text = "A€🙂Z"
        val bytes = text.toByteArray(Charsets.UTF_8)
        val first = decoder.decode(bytes.copyOfRange(0, 3), 3)
        val secondBytes = bytes.copyOfRange(3, bytes.size)
        val second = decoder.decode(secondBytes, secondBytes.size)

        assertEquals("A", first)
        assertEquals("€🙂Z", second)
        assertEquals("", decoder.finish())
    }

    @Test
    fun handlesEmptyReadsWithoutLosingPendingBytes() {
        val decoder = Utf8StreamDecoder()
        val euro = "€".toByteArray(Charsets.UTF_8)

        assertEquals("", decoder.decode(euro, 1))
        assertEquals("", decoder.decode(byteArrayOf(), 0))
        assertEquals("€", decoder.decode(euro.copyOfRange(1, 3), 2))
        assertEquals("", decoder.finish())
    }

    @Test
    fun replacesIncompleteTrailingSequenceWhenStreamFinishes() {
        val decoder = Utf8StreamDecoder()
        val emoji = "🙂".toByteArray(Charsets.UTF_8)

        assertEquals("", decoder.decode(emoji.copyOfRange(0, 2), 2))
        assertEquals("�", decoder.finish())
    }

    @Test
    fun rejectsReadCountOutsideInputArray() {
        val decoder = Utf8StreamDecoder()
        assertThrows(IllegalArgumentException::class.java) {
            decoder.decode(byteArrayOf(1, 2), 3)
        }
    }

    @Test
    fun growsReusableBuffersForLargeOutputChunks() {
        val decoder = Utf8StreamDecoder()
        val text = "terminal-output-".repeat(1000)
        val bytes = text.toByteArray(Charsets.UTF_8)

        assertEquals(text, decoder.decode(bytes, bytes.size))
        assertEquals("", decoder.finish())
    }
}
