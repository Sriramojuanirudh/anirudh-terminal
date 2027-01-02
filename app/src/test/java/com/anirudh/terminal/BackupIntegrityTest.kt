package com.anirudh.terminal

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertArrayEquals
import org.junit.Test

class BackupIntegrityTest {
    @Test
    fun copiesBytesAndProducesKnownSha256Digest() {
        val source = "abc".toByteArray(Charsets.UTF_8)
        val destination = ByteArrayOutputStream()

        val result = BackupIntegrity.copyAndDigest(ByteArrayInputStream(source), destination)

        assertArrayEquals(source, destination.toByteArray())
        assertEquals(3L, result.sizeBytes)
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            result.sha256
        )
    }

    @Test
    fun handlesEmptyFiles() {
        val destination = ByteArrayOutputStream()

        val result = BackupIntegrity.copyAndDigest(ByteArrayInputStream(byteArrayOf()), destination)

        assertEquals(0L, result.sizeBytes)
        assertEquals(0, destination.size())
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            result.sha256
        )
    }
}
