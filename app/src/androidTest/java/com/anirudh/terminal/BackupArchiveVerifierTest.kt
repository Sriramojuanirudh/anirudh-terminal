package com.anirudh.terminal

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupArchiveVerifierTest {
    @Test
    fun verifiesValidArchiveAndReportsFileCountAndBytes() {
        val archive = createArchive("Projects/readme.txt", "safe project")

        val result = BackupArchiveVerifier.verify(ByteArrayInputStream(archive))

        assertEquals(1, result.verifiedFiles)
        assertEquals("safe project".toByteArray().size.toLong(), result.totalBytes)
    }

    @Test
    fun rejectsContentThatDoesNotMatchManifestDigest() {
        val archive = createArchive("Projects/readme.txt", "changed", manifestContent = "original")

        assertThrows(IOException::class.java) {
            BackupArchiveVerifier.verify(ByteArrayInputStream(archive))
        }
    }

    @Test
    fun rejectsUnsafeTraversalPath() {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            zip.putNextEntry(ZipEntry("../outside.txt"))
            zip.write("no".toByteArray())
            zip.closeEntry()
        }

        assertThrows(IOException::class.java) {
            BackupArchiveVerifier.verify(ByteArrayInputStream(bytes.toByteArray()))
        }
    }

    @Test
    fun rejectsArchiveWithoutManifest() {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { }

        assertThrows(IOException::class.java) {
            BackupArchiveVerifier.verify(ByteArrayInputStream(bytes.toByteArray()))
        }
    }

    private fun createArchive(
        path: String,
        content: String,
        manifestContent: String = content
    ): ByteArray {
        val data = content.toByteArray()
        val expected = manifestContent.toByteArray()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(expected)
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        val manifest = JSONObject()
            .put("product", "Anirudh Terminal")
            .put("backupVersion", 1)
            .put("integrityAlgorithm", "SHA-256")
            .put("files", JSONArray().put(
                JSONObject()
                    .put("path", path)
                    .put("sizeBytes", expected.size)
                    .put("sha256", digest)
            ))
            .toString()
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            zip.putNextEntry(ZipEntry(path))
            zip.write(data)
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("BACKUP-INFO.json"))
            zip.write(manifest.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        return bytes.toByteArray()
    }
}
