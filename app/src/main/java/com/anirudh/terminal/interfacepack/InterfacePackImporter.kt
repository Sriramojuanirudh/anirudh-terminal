package com.anirudh.terminal.interfacepack

import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipInputStream

data class InstalledInterfacePack(
    val packId: String,
    val version: String,
    val displayName: String,
    val sceneFile: String,
    val directory: File,
    val assetCount: Int,
    val totalBytes: Long
)

sealed class InterfacePackImportResult {
    data class Success(val pack: InstalledInterfacePack) : InterfacePackImportResult()
    data class Failure(val reason: String) : InterfacePackImportResult()
}

/** Imports an asset-only ZIP into app-private storage. No archive-provided code is executed. */
object InterfacePackImporter {
    const val MAX_MANIFEST_BYTES = 64 * 1024
    private const val BUFFER_SIZE = 32 * 1024

    fun import(
        input: InputStream,
        packsRoot: File,
        currentAppVersionCode: Int,
        decodeManifest: (ByteArray) -> InterfacePackManifest
    ): InterfacePackImportResult {
        val stage = File(packsRoot, ".staging-" + System.nanoTime())
        try {
            if (!packsRoot.exists() && !packsRoot.mkdirs()) return failure("Cannot create package storage.")
            if (!packsRoot.isDirectory) return failure("Package storage is not a directory.")
            if (!stage.mkdir()) return failure("Cannot create temporary package directory.")

            val entries = mutableListOf<InterfacePackEntry>()
            val hashes = linkedMapOf<String, String>()
            val seenArchivePaths = mutableSetOf<String>()
            var manifest: InterfacePackManifest? = null
            var totalBytes = 0L
            var entryCount = 0
            ZipInputStream(BufferedInputStream(input)).use { zip ->
                var entry = zip.nextEntry ?: return failure("ZIP archive is empty.")
                if (entry.name.replace('\\', '/') != "manifest.json" || entry.isDirectory) {
                    return failure("The first ZIP entry must be root manifest.json.")
                }
                val manifestBytes = readBounded(zip, MAX_MANIFEST_BYTES)
                    ?: return failure("Manifest exceeds the 64 KiB limit.")
                entries += InterfacePackEntry("manifest.json", manifestBytes.size.toLong())
                totalBytes += manifestBytes.size
                manifest = try {
                    decodeManifest(manifestBytes)
                } catch (_: Exception) {
                    return failure("Manifest JSON is invalid or unsupported.")
                }
                writeBytes(File(stage, "manifest.json"), manifestBytes)
                zip.closeEntry()
                entryCount++

                while (true) {
                    entry = zip.nextEntry ?: break
                    entryCount++
                    if (entryCount > InterfacePackValidator.MAX_ENTRIES) {
                        return failure("Package contains too many ZIP entries.")
                    }
                    val normalized = normalizeEntryPath(entry.name)
                        ?: return failure("Unsafe ZIP entry path: ${entry.name}")
                    if (normalized == "manifest.json") return failure("Manifest must appear only once.")
                    if (!seenArchivePaths.add(normalized.lowercase(Locale.ROOT))) {
                        return failure("Duplicate or case-colliding ZIP entry: ${normalized}")
                    }
                    if (entry.isDirectory) {
                        entries += InterfacePackEntry(normalized, 0L, isDirectory = true)
                        val directory = safeDestination(stage, normalized)
                            ?: return failure("Unsafe directory destination.")
                        if (!directory.exists() && !directory.mkdirs()) return failure("Cannot create package directory.")
                        zip.closeEntry()
                        continue
                    }

                    val extension = normalized.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    val allowed = setOf("glb", "gltf", "bin", "png", "jpg", "jpeg", "webp", "ktx2", "json")
                    if (extension !in allowed) return failure("Unsupported asset type: ${normalized}")
                    val destination = safeDestination(stage, normalized)
                        ?: return failure("Unsafe asset destination.")
                    val parent = destination.parentFile
                    if (parent != null && !parent.exists() && !parent.mkdirs()) {
                        return failure("Cannot create asset directory.")
                    }

                    val digest = MessageDigest.getInstance("SHA-256")
                    var fileBytes = 0L
                    val buffer = ByteArray(BUFFER_SIZE)
                    FileOutputStream(destination).use { output ->
                        while (true) {
                            val read = zip.read(buffer)
                            if (read < 0) break
                            fileBytes += read
                            totalBytes += read
                            if (fileBytes > InterfacePackValidator.MAX_FILE_BYTES) {
                                return failure("Asset exceeds the 150 MiB limit: ${normalized}")
                            }
                            if (totalBytes > InterfacePackValidator.MAX_TOTAL_BYTES) {
                                return failure("Package exceeds the 500 MiB total limit.")
                            }
                            digest.update(buffer, 0, read)
                            output.write(buffer, 0, read)
                        }
                    }
                    zip.closeEntry()
                    entries += InterfacePackEntry(normalized, fileBytes)
                    hashes[normalized] = digest.digest().joinToString("") { "%02x".format(it) }
                }
            }

            val decoded = manifest ?: return failure("Manifest is missing.")
            val validation = InterfacePackValidator.validate(decoded, entries, currentAppVersionCode)
            if (!validation.valid) return failure(validation.errors.joinToString(" "))
            val expectedHashes = decoded.assetSha256
            if (expectedHashes.keys != hashes.keys) {
                return failure("Manifest SHA-256 list must exactly match all packaged assets.")
            }
            for ((assetPath, actualHash) in hashes) {
                val expected = expectedHashes[assetPath]
                if (expected == null || !expected.matches(Regex("[a-fA-F0-9]{64}")) ||
                    !actualHash.equals(expected, ignoreCase = true)) {
                    return failure("SHA-256 verification failed for ${assetPath}.")
                }
            }

            val packRoot = File(packsRoot, decoded.packId)
            if (!packRoot.exists() && !packRoot.mkdirs()) return failure("Cannot create pack version directory.")
            val destination = File(packRoot, decoded.version)
            if (destination.exists()) return failure("This pack version is already installed.")
            try {
                java.nio.file.Files.move(
                    stage.toPath(),
                    destination.toPath(),
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: Exception) {
                return failure("Storage could not atomically install the validated package.")
            }

            return InterfacePackImportResult.Success(
                InstalledInterfacePack(
                    decoded.packId,
                    decoded.version,
                    decoded.displayName,
                    decoded.sceneFile,
                    destination,
                    hashes.size,
                    totalBytes
                )
            )
        } catch (error: Exception) {
            return failure(error.message?.take(180) ?: "Package import failed.")
        } finally {
            if (stage.exists()) stage.deleteRecursively()
        }
    }

    private fun readBounded(input: InputStream, limit: Int): ByteArray? {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            if (output.size() + read > limit) return null
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private fun writeBytes(file: File, bytes: ByteArray) {
        val parent = file.parentFile
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw IllegalStateException("Cannot create manifest directory.")
        }
        FileOutputStream(file).use { it.write(bytes) }
    }

    private fun normalizeEntryPath(raw: String): String? {
        val normalized = raw.replace('\\', '/')
        val withoutTrailingSlash = normalized.removeSuffix("/")
        val segments = withoutTrailingSlash.split('/')
        if (withoutTrailingSlash.isBlank() || normalized.startsWith('/') ||
            segments.any { it.isBlank() || it == "." || it == ".." } ||
            withoutTrailingSlash.contains(':') || withoutTrailingSlash.any(Char::isISOControl) ||
            withoutTrailingSlash.length > 180) return null
        return withoutTrailingSlash
    }

    private fun safeDestination(root: File, relativePath: String): File? {
        val destination = File(root, relativePath)
        val prefix = root.canonicalPath + File.separator
        return if (destination.canonicalPath.startsWith(prefix)) destination else null
    }

    private fun failure(reason: String) = InterfacePackImportResult.Failure(reason)
}
