package com.anirudh.terminal

import android.util.JsonReader
import android.util.JsonToken
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.security.MessageDigest
import java.util.zip.ZipInputStream

internal data class BackupArchiveVerification(
    val verifiedFiles: Int,
    val totalBytes: Long
)

/**
 * Validates a version-1 Anirudh Terminal archive without extracting or modifying user data.
 * All entry content is streamed; only bounded manifest metadata is retained in memory.
 */
internal object BackupArchiveVerifier {
    private const val MAX_MANIFEST_BYTES = 1024 * 1024
    private const val MAX_ENTRIES = 10_000
    private const val MAX_FILE_BYTES = 150L * 1024L * 1024L
    private const val MAX_TOTAL_BYTES = 1024L * 1024L * 1024L

    private data class ActualFile(val sizeBytes: Long, val sha256: String)

    fun verify(input: InputStream): BackupArchiveVerification = process(input, null)

    /**
     * Revalidates and extracts only into a new private staging directory.
     * Live app data is never modified by this operation.
     */
    fun verifyAndStage(input: InputStream, stagingRoot: File): BackupArchiveVerification {
        if (stagingRoot.exists() && (stagingRoot.list()?.isNotEmpty() != false)) {
            throw IOException("Restore staging directory must be empty.")
        }
        if (!stagingRoot.exists() && !stagingRoot.mkdirs()) {
            throw IOException("Could not create restore staging directory.")
        }
        return try {
            process(input, stagingRoot)
        } catch (error: Exception) {
            stagingRoot.deleteRecursively()
            throw error
        }
    }

    private fun process(input: InputStream, stagingRoot: File?): BackupArchiveVerification {
        val actualFiles = linkedMapOf<String, ActualFile>()
        var manifestBytes: ByteArray? = null
        var totalBytes = 0L
        var entryCount = 0

        ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory) throw IOException("Directory entries are not supported in this backup.")
                entryCount++
                if (entryCount > MAX_ENTRIES + 1) throw IOException("Backup contains too many entries.")
                val path = entry.name
                validateArchivePath(path)

                if (path == MANIFEST_PATH) {
                    if (manifestBytes != null) throw IOException("Backup contains duplicate manifests.")
                    manifestBytes = readBounded(zip, MAX_MANIFEST_BYTES)
                } else {
                    if (actualFiles.containsKey(path)) throw IOException("Backup contains duplicate file paths.")
                    val remainingTotal = MAX_TOTAL_BYTES - totalBytes
                    val destination = stagingRoot?.let { stagedFile(it, path) }
                    val integrity = if (destination == null) {
                        digestBounded(zip, minOf(MAX_FILE_BYTES, remainingTotal), path, null)
                    } else {
                        destination.parentFile?.let { parent ->
                            if (!parent.exists() && !parent.mkdirs()) {
                                throw IOException("Could not create restore staging folder.")
                            }
                        }
                        if (!destination.createNewFile()) throw IOException("Duplicate staged backup path.")
                        FileOutputStream(destination).use { output ->
                            digestBounded(zip, minOf(MAX_FILE_BYTES, remainingTotal), path, output)
                        }
                    }
                    totalBytes += integrity.sizeBytes
                    actualFiles[path] = integrity
                }
                zip.closeEntry()
            }
        }

        val manifest = manifestBytes ?: throw IOException("Backup manifest is missing.")
        val expectedFiles = parseManifest(manifest)
        if (expectedFiles.keys != actualFiles.keys) {
            throw IOException("Backup contents do not match the manifest file list.")
        }
        expectedFiles.forEach { (path, expected) ->
            val actual = actualFiles[path] ?: throw IOException("Backup file is missing: $path")
            if (actual.sizeBytes != expected.sizeBytes ||
                !actual.sha256.equals(expected.sha256, ignoreCase = true)
            ) {
                throw IOException("Backup integrity check failed: $path")
            }
            if (stagingRoot != null && expected.executable) {
                val staged = stagedFile(stagingRoot, path)
                if (!staged.setExecutable(true, true)) {
                    throw IOException("Could not restore executable permission: $path")
                }
            }
        }
        return BackupArchiveVerification(actualFiles.size, totalBytes)
    }

    private data class ExpectedFile(val sizeBytes: Long, val sha256: String, val executable: Boolean)

    /**
     * Strictly parses the manifest. JSONObject silently accepts duplicate keys and
     * coerces some values, which is not acceptable for security-sensitive metadata.
     */
    private fun parseManifest(bytes: ByteArray): Map<String, ExpectedFile> {
        val result = linkedMapOf<String, ExpectedFile>()
        val topLevelFields = linkedSetOf<String>()
        var product: String? = null
        var backupVersion: Long? = null
        var createdAt: Long? = null
        var integrityAlgorithm: String? = null
        var hasFiles = false
        var hasContents = false
        var privacy: String? = null

        try {
            JsonReader(InputStreamReader(ByteArrayInputStream(bytes), Charsets.UTF_8)).use { reader ->
                reader.isLenient = false
                reader.beginObject()
                while (reader.hasNext()) {
                    val name = reader.nextName()
                    if (!topLevelFields.add(name)) {
                        throw IOException("Backup manifest contains a duplicate field.")
                    }
                    when (name) {
                        "product" -> product = readString(reader, "product")
                        "backupVersion" -> {
                            backupVersion = readInteger(reader, "backupVersion")
                        }
                        "createdAt" -> {
                            createdAt = readInteger(reader, "createdAt")
                        }
                        "integrityAlgorithm" -> integrityAlgorithm = readString(reader, "integrityAlgorithm")
                        "privacy" -> privacy = readString(reader, "privacy")
                        "contents" -> {
                            requireToken(reader, JsonToken.BEGIN_ARRAY, "contents")
                            reader.beginArray()
                            var count = 0
                            while (reader.hasNext()) {
                                readString(reader, "contents item")
                                count++
                                if (count > 32) throw IOException("Backup manifest contents list is too large.")
                            }
                            reader.endArray()
                            hasContents = true
                        }
                        "files" -> {
                            requireToken(reader, JsonToken.BEGIN_ARRAY, "files")
                            reader.beginArray()
                            while (reader.hasNext()) {
                                if (result.size >= MAX_ENTRIES) {
                                    throw IOException("Backup manifest contains too many files.")
                                }
                                val (path, expected) = readFileRecord(reader)
                                if (result.put(path, expected) != null) {
                                    throw IOException("Backup manifest contains duplicate file paths.")
                                }
                            }
                            reader.endArray()
                            hasFiles = true
                        }
                        else -> throw IOException("Backup manifest contains an unexpected field.")
                    }
                }
                reader.endObject()
                if (reader.peek() != JsonToken.END_DOCUMENT) {
                    throw IOException("Backup manifest contains trailing data.")
                }
            }
        } catch (error: IOException) {
            throw error
        } catch (error: Exception) {
            throw IOException("Backup manifest is malformed.", error)
        }

        val requiredFields = setOf(
            "product", "backupVersion", "createdAt", "contents",
            "integrityAlgorithm", "privacy", "files"
        )
        if (topLevelFields != requiredFields || !hasFiles || !hasContents) {
            throw IOException("Backup manifest is missing required fields.")
        }
        if (product != "Anirudh Terminal") throw IOException("This is not an Anirudh Terminal backup.")
        if (backupVersion != 1L) throw IOException("Unsupported backup version.")
        if (createdAt == null || createdAt <= 0L) throw IOException("Invalid backup creation time.")
        if (integrityAlgorithm != "SHA-256") throw IOException("Unsupported backup integrity algorithm.")
        if (privacy.isNullOrBlank()) throw IOException("Backup privacy metadata is missing.")
        return result
    }

    private fun readFileRecord(reader: JsonReader): Pair<String, ExpectedFile> {
        requireToken(reader, JsonToken.BEGIN_OBJECT, "file record")
        reader.beginObject()
        val fields = linkedSetOf<String>()
        var path: String? = null
        var sizeBytes: Long? = null
        var sha256: String? = null
        var executable = false

        while (reader.hasNext()) {
            val name = reader.nextName()
            if (!fields.add(name)) throw IOException("Backup manifest contains a duplicate file field.")
            when (name) {
                "path" -> path = readString(reader, "file path")
                "sizeBytes" -> {
                    sizeBytes = readInteger(reader, "file size")
                }
                "sha256" -> sha256 = readString(reader, "file digest")
                "executable" -> {
                    requireToken(reader, JsonToken.BOOLEAN, "executable flag")
                    executable = reader.nextBoolean()
                }
                else -> throw IOException("Backup manifest contains an unexpected file field.")
            }
        }
        reader.endObject()

        val legacyFields = setOf("path", "sizeBytes", "sha256")
        val currentFields = legacyFields + "executable"
        if (fields != legacyFields && fields != currentFields) {
            throw IOException("Backup manifest file record is incomplete.")
        }
        val safePath = path ?: throw IOException("Backup manifest file path is missing.")
        validateArchivePath(safePath)
        if (safePath == MANIFEST_PATH) throw IOException("Manifest cannot list itself as a data file.")
        val size = sizeBytes ?: throw IOException("Backup manifest file size is missing.")
        if (size < 0L || size > MAX_FILE_BYTES) throw IOException("Invalid file size in backup manifest.")
        val digest = sha256 ?: throw IOException("Backup manifest file digest is missing.")
        if (!digest.matches(Regex("[0-9a-fA-F]{64}"))) {
            throw IOException("Invalid SHA-256 value in backup manifest.")
        }
        return safePath to ExpectedFile(size, digest, executable)
    }

    private fun readString(reader: JsonReader, label: String): String {
        requireToken(reader, JsonToken.STRING, label)
        return reader.nextString()
    }

    private fun readInteger(reader: JsonReader, label: String): Long {
        requireToken(reader, JsonToken.NUMBER, label)
        val raw = reader.nextString()
        if (!raw.matches(Regex("0|[1-9][0-9]*"))) {
            throw IOException("Backup manifest has an invalid $label value.")
        }
        return raw.toLongOrNull()
            ?: throw IOException("Backup manifest has an out-of-range $label value.")
    }

    private fun requireToken(reader: JsonReader, expected: JsonToken, label: String) {
        if (reader.peek() != expected) throw IOException("Backup manifest has an invalid $label value.")
    }

    private fun validateArchivePath(path: String) {
        if (path.isBlank() || path.startsWith("/") || path.contains('\\') ||
            path.split('/').any { it.isBlank() || it == "." || it == ".." } ||
            path.contains(':')
        ) {
            throw IOException("Backup contains an unsafe file path.")
        }
        val allowed = path.startsWith("Projects/") ||
            path.startsWith("Terminal/") ||
            (path.startsWith("Learning/") && isAllowedLearningFile(path.removePrefix("Learning/")))
        if (!allowed && path != MANIFEST_PATH) {
            throw IOException("Backup contains an unexpected file path.")
        }
    }

    private fun isAllowedLearningFile(name: String): Boolean =
        !name.contains('/') && (
            name == "terminal_preferences.xml" ||
                name == "terminal_learning.xml" ||
                name.startsWith("terminal_learning_") && name.endsWith(".xml") ||
                name.startsWith("terminal_assessment_") && name.endsWith(".xml") ||
                name.startsWith("terminal_achievements_") && name.endsWith(".xml") ||
                name.startsWith("terminal_practice_") && name.endsWith(".xml")
            )

    private fun digestBounded(
        input: InputStream,
        maxBytes: Long,
        path: String,
        output: java.io.OutputStream?
    ): ActualFile {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) continue
            if (total > maxBytes - count) {
                throw IOException("Backup size limit exceeded while reading: $path")
            }
            total += count
            digest.update(buffer, 0, count)
            output?.write(buffer, 0, count)
        }
        return ActualFile(total, digest.digest().joinToString("") {
            "%02x".format(it.toInt() and 0xff)
        })
    }

    private fun stagedFile(root: File, archivePath: String): File {
        val relative = when {
            archivePath.startsWith("Projects/") -> "projects/" + archivePath.removePrefix("Projects/")
            archivePath.startsWith("Terminal/") -> "terminal/" + archivePath.removePrefix("Terminal/")
            archivePath.startsWith("Learning/") -> "learning/" + archivePath.removePrefix("Learning/")
            else -> throw IOException("Unexpected backup staging path.")
        }
        val canonicalRoot = root.canonicalFile
        val destination = File(canonicalRoot, relative).canonicalFile
        if (!destination.toPath().startsWith(canonicalRoot.toPath())) {
            throw IOException("Backup staging path escapes its destination.")
        }
        return destination
    }

    private fun readBounded(input: InputStream, maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (output.size() + count > maxBytes) throw IOException("Backup manifest exceeds the size limit.")
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private const val MANIFEST_PATH = "BACKUP-INFO.json"
}
