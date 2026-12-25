package com.anirudh.terminal.interfacepack

import java.util.Locale

data class InterfacePackEntry(val path: String, val uncompressedBytes: Long, val isDirectory: Boolean = false)
data class InterfacePackManifest(
    val packId: String,
    val version: String,
    val minimumAppVersionCode: Int,
    val sceneFile: String,
    val displayName: String,
    val assetSha256: Map<String, String> = emptyMap()
)
data class InterfacePackValidation(
    val valid: Boolean,
    val errors: List<String>,
    val totalUncompressedBytes: Long,
    val assetCount: Int
)

/** Validates metadata and ZIP entry metadata before any package content is extracted. */
object InterfacePackValidator {
    const val MAX_ENTRIES = 250
    const val MAX_FILE_BYTES = 150L * 1024L * 1024L
    const val MAX_TOTAL_BYTES = 500L * 1024L * 1024L
    private val allowedExtensions = setOf("glb", "gltf", "bin", "png", "jpg", "jpeg", "webp", "ktx2", "json")
    private val idPattern = Regex("[a-z0-9][a-z0-9._-]{2,63}")
    private val versionPattern = Regex("[0-9]{1,6}\\.[0-9]{1,6}\\.[0-9]{1,6}")

    fun validate(manifest: InterfacePackManifest, entries: List<InterfacePackEntry>, currentAppVersionCode: Int): InterfacePackValidation {
        val errors = mutableListOf<String>()
        val files = entries.filterNot { it.isDirectory }
        if (entries.size > MAX_ENTRIES) errors += "Package contains more than $MAX_ENTRIES entries."
        if (manifest.packId != manifest.packId.lowercase(Locale.ROOT) || !idPattern.matches(manifest.packId)) {
            errors += "Pack ID must be 3–64 lowercase letters, digits, dots, underscores or hyphens."
        }
        if (!versionPattern.matches(manifest.version)) errors += "Pack version must use MAJOR.MINOR.PATCH format."
        if (manifest.minimumAppVersionCode < 1 || manifest.minimumAppVersionCode > currentAppVersionCode) {
            errors += "This pack requires a newer or invalid app version."
        }
        if (manifest.displayName.isBlank() || manifest.displayName.length > 48 || manifest.displayName.any(Char::isISOControl)) {
            errors += "Display name must contain 1–48 printable characters."
        }

        val seen = mutableSetOf<String>()
        var total = 0L
        entries.forEach { entry ->
            val rawPath = entry.path.replace('\\', '/')
            val normalized = if (entry.isDirectory) rawPath.removeSuffix("/") else rawPath
            val segments = normalized.split('/')
            if (normalized.isBlank() || normalized.startsWith('/') || normalized.startsWith("//") ||
                segments.any { it.isBlank() || it == "." || it == ".." } ||
                normalized.contains(':') || normalized.any(Char::isISOControl)) {
                errors += "Unsafe archive path: ${entry.path}"
            }
            if (normalized.length > 180) errors += "Archive path is too long: ${entry.path}"
            if (!seen.add(normalized.lowercase(Locale.ROOT))) errors += "Duplicate archive path: ${entry.path}"

            if (entry.isDirectory) {
                if (entry.uncompressedBytes != 0L) errors += "Directory entry contains unexpected data: ${entry.path}"
            } else {
                if (entry.uncompressedBytes < 0 || entry.uncompressedBytes > MAX_FILE_BYTES) {
                    errors += "Asset exceeds the per-file size limit: ${entry.path}"
                } else if (entry.uncompressedBytes > MAX_TOTAL_BYTES - total) {
                    total = MAX_TOTAL_BYTES + 1
                } else {
                    total += entry.uncompressedBytes
                }
                val extension = normalized.substringAfterLast('.', "").lowercase(Locale.ROOT)
                if (extension !in allowedExtensions) errors += "Unsupported asset type: ${entry.path}"
            }
        }
        if (total > MAX_TOTAL_BYTES) errors += "Package exceeds the 500 MiB uncompressed size limit."
        if (files.none { it.path.replace('\\', '/') == "manifest.json" }) errors += "Root manifest.json is required."
        val scene = manifest.sceneFile.replace('\\', '/')
        if (scene.startsWith('/') || scene.split('/').any { it.isBlank() || it == "." || it == ".." } ||
            files.none { it.path.replace('\\', '/') == scene }) {
            errors += "The declared scene file is missing or has an unsafe path."
        } else if (scene.substringAfterLast('.', "").lowercase(Locale.ROOT) !in setOf("glb", "gltf")) {
            errors += "The scene file must be GLB or glTF."
        }
        return InterfacePackValidation(errors.isEmpty(), errors.distinct(), total, files.size)
    }
}
