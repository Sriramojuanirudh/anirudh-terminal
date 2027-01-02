package com.anirudh.terminal

import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest

internal data class BackupFileIntegrity(
    val sizeBytes: Long,
    val sha256: String
)

/** Copies a backup entry without buffering the complete file in memory. */
internal data class BackupVerificationResult(
    val actual: BackupFileIntegrity,
    val matches: Boolean
)

internal object BackupIntegrity {
    fun verify(
        input: InputStream,
        expectedSizeBytes: Long,
        expectedSha256: String
    ): BackupVerificationResult {
        require(expectedSizeBytes >= 0) { "Expected size cannot be negative." }
        require(expectedSha256.matches(Regex("[0-9a-fA-F]{64}"))) {
            "Expected SHA-256 must contain exactly 64 hexadecimal characters."
        }
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var totalBytes = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) continue
            digest.update(buffer, 0, count)
            totalBytes += count
        }
        val actual = BackupFileIntegrity(totalBytes, digest.digest().toHex())
        return BackupVerificationResult(
            actual = actual,
            matches = actual.sizeBytes == expectedSizeBytes &&
                actual.sha256.equals(expectedSha256, ignoreCase = true)
        )
    }

    fun copyAndDigest(input: InputStream, output: OutputStream): BackupFileIntegrity {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var totalBytes = 0L

        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) continue
            digest.update(buffer, 0, count)
            output.write(buffer, 0, count)
            totalBytes += count
        }

        return BackupFileIntegrity(totalBytes, digest.digest().toHex())
    }

    private fun ByteArray.toHex(): String = buildString(size * 2) {
        this@toHex.forEach { byte ->
            val value = byte.toInt() and 0xff
            append(HEX[value ushr 4])
            append(HEX[value and 0x0f])
        }
    }

    private const val HEX = "0123456789abcdef"
}
