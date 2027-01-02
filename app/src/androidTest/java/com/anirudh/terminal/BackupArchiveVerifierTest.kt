package com.anirudh.terminal

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
    fun rejectsManifestThatListsMissingArchiveEntry() {
        val archive = createArchive("Projects/actual.txt", "actual")
        // The helper creates a self-consistent archive; this assertion covers a different path
        // being present than the expected manifest path by replacing the ZIP data entry.
        val altered = replaceZipEntry(archive, "Projects/actual.txt", "Projects/other.txt")
        assertThrows(IOException::class.java) {
            BackupArchiveVerifier.verify(ByteArrayInputStream(altered))
        }
    }

    @Test
    fun rejectsUnexpectedArchiveRoot() {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            zip.putNextEntry(ZipEntry("Unexpected/file.txt"))
            zip.write("no".toByteArray())
            zip.closeEntry()
        }
        assertThrows(IOException::class.java) {
            BackupArchiveVerifier.verify(ByteArrayInputStream(bytes.toByteArray()))
        }
    }

    @Test
    fun stagesVerifiedFilesOnlyInsidePrivateDestination() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val stage = File(context.cacheDir, "backup-stage-${System.nanoTime()}")

        val result = BackupArchiveVerifier.verifyAndStage(
            ByteArrayInputStream(createArchive("Projects/readme.txt", "staged safely")),
            stage
        )

        assertEquals(1, result.verifiedFiles)
        assertTrue(File(stage, "projects/readme.txt").readText() == "staged safely")
        stage.deleteRecursively()
    }

    @Test
    fun removesPartialStagingWhenArchiveIntegrityFails() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val stage = File(context.cacheDir, "backup-stage-invalid-${System.nanoTime()}")

        assertThrows(IOException::class.java) {
            BackupArchiveVerifier.verifyAndStage(
                ByteArrayInputStream(
                    createArchive("Projects/readme.txt", "tampered", manifestContent = "original")
                ),
                stage
            )
        }

        assertFalse(stage.exists())
    }

    @Test
    fun rejectsArchiveWithoutManifest() {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { }

        assertThrows(IOException::class.java) {
            BackupArchiveVerifier.verify(ByteArrayInputStream(bytes.toByteArray()))
        }
    }

    @Test
    fun rejectsDuplicateTopLevelManifestKeys() {
        val valid = createManifest("Projects/readme.txt", "abc")
        val duplicate = valid.replace(
            "\"product\":\"Anirudh Terminal\"",
            "\"product\":\"Anirudh Terminal\",\"product\":\"Anirudh Terminal\""
        )
        assertThrows(IOException::class.java) {
            BackupArchiveVerifier.verify(ByteArrayInputStream(
                createArchive("Projects/readme.txt", "abc", manifestOverride = duplicate)
            ))
        }
    }

    @Test
    fun rejectsDuplicateFileRecordKeys() {
        val valid = createManifest("Projects/readme.txt", "abc")
        val duplicate = Regex("\"path\"\\s*:\\s*\"Projects/readme\\.txt\"").replaceFirst(
            valid,
            "\"path\":\"Projects/readme.txt\",\"path\":\"Projects/readme.txt\""
        )
        assertTrue("Duplicate-key fixture must actually contain two path fields.", duplicate != valid)
        assertThrows(IOException::class.java) {
            BackupArchiveVerifier.verify(ByteArrayInputStream(
                createArchive("Projects/readme.txt", "abc", manifestOverride = duplicate)
            ))
        }
    }

    @Test
    fun rejectsUnknownManifestFields() {
        val valid = createManifest("Projects/readme.txt", "abc")
        val unexpected = valid.replace(
            "\"privacy\":\"Created locally.\"",
            "\"privacy\":\"Created locally.\",\"unexpected\":true"
        )
        assertThrows(IOException::class.java) {
            BackupArchiveVerifier.verify(ByteArrayInputStream(
                createArchive("Projects/readme.txt", "abc", manifestOverride = unexpected)
            ))
        }
    }

    @Test
    fun rejectsStringCoercionForNumericFileSize() {
        val valid = createManifest("Projects/readme.txt", "abc")
        val invalidType = valid.replace("\"sizeBytes\":3", "\"sizeBytes\":\"3\"")
        assertThrows(IOException::class.java) {
            BackupArchiveVerifier.verify(ByteArrayInputStream(
                createArchive("Projects/readme.txt", "abc", manifestOverride = invalidType)
            ))
        }
    }

    @Test
    fun rejectsDecimalNumberForIntegerFileSize() {
        val valid = createManifest("Projects/readme.txt", "abc")
        val invalidType = valid.replace("\"sizeBytes\":3", "\"sizeBytes\":3.0")
        assertThrows(IOException::class.java) {
            BackupArchiveVerifier.verify(ByteArrayInputStream(
                createArchive("Projects/readme.txt", "abc", manifestOverride = invalidType)
            ))
        }
    }

    @Test
    fun verifiesProfileScopedLearningProgressFiles() {
        val archive = createArchive("Learning/terminal_learning_profile123.xml", "<map/>")
        val result = BackupArchiveVerifier.verify(ByteArrayInputStream(archive))
        assertEquals(1, result.verifiedFiles)
    }

    @Test
    fun stagesProfileScopedLearningProgressFiles() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val stage = File(context.cacheDir, "backup-learning-stage-\${System.nanoTime()}")
        val archive = createArchive("Learning/terminal_learning_profile123.xml", "<map/>")

        BackupArchiveVerifier.verifyAndStage(ByteArrayInputStream(archive), stage)

        assertTrue(File(stage, "learning/terminal_learning_profile123.xml").readText() == "<map/>")
        stage.deleteRecursively()
    }

    @Test
    fun rejectsProfileRegistryFromLearningArchiveRoot() {
        val archive = createArchive("Learning/anirudh_local_profiles.xml", "encrypted")
        assertThrows(IOException::class.java) {
            BackupArchiveVerifier.verify(ByteArrayInputStream(archive))
        }
    }

    @Test
    fun rejectsNestedLearningPreferencePath() {
        val archive = createArchive("Learning/terminal_learning_profile123/nested.xml", "<map/>")
        assertThrows(IOException::class.java) {
            BackupArchiveVerifier.verify(ByteArrayInputStream(archive))
        }
    }

    @Test
    fun stagesExecutablePermissionFromManifest() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val stage = File(context.cacheDir, "backup-executable-stage-\${System.nanoTime()}")
        val manifest = createManifest("Projects/tool.sh", "echo ready").replace(
            "\"executable\":false",
            "\"executable\":true"
        )
        val archive = createArchive("Projects/tool.sh", "echo ready", manifestOverride = manifest)

        BackupArchiveVerifier.verifyAndStage(ByteArrayInputStream(archive), stage)

        assertTrue(File(stage, "projects/tool.sh").canExecute())
        stage.deleteRecursively()
    }

    @Test
    fun acceptsOlderIntegrityManifestWithoutExecutableField() {
        val manifest = createManifest("Projects/readme.txt", "safe", includeExecutable = false)
        val archive = createArchive("Projects/readme.txt", "safe", manifestOverride = manifest)
        val result = BackupArchiveVerifier.verify(ByteArrayInputStream(archive))
        assertEquals(1, result.verifiedFiles)
    }

    @Test
    fun rejectsNonBooleanExecutableMetadata() {
        val manifest = createManifest("Projects/tool.sh", "echo ready").replace(
            "\"executable\":false",
            "\"executable\":\"true\""
        )
        val archive = createArchive("Projects/tool.sh", "echo ready", manifestOverride = manifest)
        assertThrows(IOException::class.java) {
            BackupArchiveVerifier.verify(ByteArrayInputStream(archive))
        }
    }

    private fun replaceZipEntry(source: ByteArray, oldPath: String, newPath: String): ByteArray {
        val output = ByteArrayOutputStream()
        java.util.zip.ZipInputStream(ByteArrayInputStream(source)).use { input ->
            ZipOutputStream(output).use { zip ->
                while (true) {
                    val entry = input.nextEntry ?: break
                    zip.putNextEntry(ZipEntry(if (entry.name == oldPath) newPath else entry.name))
                    input.copyTo(zip)
                    zip.closeEntry()
                }
            }
        }
        return output.toByteArray()
    }

    private fun createArchive(
        path: String,
        content: String,
        manifestContent: String = content,
        manifestOverride: String? = null
    ): ByteArray {
        val manifest = manifestOverride ?: createManifest(path, manifestContent)
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            zip.putNextEntry(ZipEntry(path))
            zip.write(content.toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("BACKUP-INFO.json"))
            zip.write(manifest.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        return bytes.toByteArray()
    }

    private fun createManifest(
        path: String,
        expectedContent: String,
        includeExecutable: Boolean = true
    ): String {
        val expected = expectedContent.toByteArray()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(expected)
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        val fileRecord = JSONObject()
            .put("path", path)
            .put("sizeBytes", expected.size)
            .put("sha256", digest)
        if (includeExecutable) fileRecord.put("executable", false)
        return JSONObject()
            .put("product", "Anirudh Terminal")
            .put("backupVersion", 1)
            .put("createdAt", 1L)
            .put("contents", JSONArray()
                .put("Projects")
                .put("Terminal configuration")
                .put("Learning progress and achievements"))
            .put("files", JSONArray().put(fileRecord))
            .put("integrityAlgorithm", "SHA-256")
            .put("privacy", "Created locally.")
            .toString()
    }

}
