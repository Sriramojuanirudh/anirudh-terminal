package com.anirudh.terminal

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupIntegrityVerificationTest {
    @Test
    fun acceptsMatchingSizeAndSha256() {
        val result = BackupIntegrity.verify(
            ByteArrayInputStream("abc".toByteArray()),
            3L,
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        )

        assertTrue(result.matches)
        assertEquals(3L, result.actual.sizeBytes)
    }

    @Test
    fun rejectsModifiedContent() {
        val result = BackupIntegrity.verify(
            ByteArrayInputStream("abd".toByteArray()),
            3L,
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        )

        assertFalse(result.matches)
    }

    @Test
    fun rejectsSizeMismatchEvenWhenDigestMatches() {
        val result = BackupIntegrity.verify(
            ByteArrayInputStream("abc".toByteArray()),
            4L,
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        )

        assertFalse(result.matches)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMalformedExpectedDigest() {
        BackupIntegrity.verify(ByteArrayInputStream(byteArrayOf()), 0L, "not-a-digest")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeExpectedSize() {
        BackupIntegrity.verify(ByteArrayInputStream(byteArrayOf()), -1L, "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")
    }
}
