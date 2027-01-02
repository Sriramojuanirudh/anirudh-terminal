package com.anirudh.terminal

/**
 * Pure policy layer for SAF-backed project synchronization.
 * It never opens, copies, deletes or overwrites files. The SAF transport layer must apply
 * these decisions only after validating the persisted tree grant and rechecking hashes.
 */
internal data class SyncFileSnapshot(
    val relativePath: String,
    val sha256: String,
    val sizeBytes: Long
)

internal data class ProjectSyncManifest(
    val files: List<SyncFileSnapshot>
)

internal enum class ProjectSyncAction {
    NO_CHANGE,
    IMPORT_FROM_TERMUX,
    EXPORT_TO_TERMUX,
    DELETE_LOCAL,
    DELETE_TERMUX,
    CONFLICT
}

internal data class ProjectSyncDecision(
    val relativePath: String,
    val action: ProjectSyncAction,
    val reason: String
)

internal object TermuxProjectSyncPolicy {
    const val MAX_FILES = 20_000
    const val MAX_FILE_BYTES = 256L * 1024 * 1024
    const val MAX_TOTAL_BYTES = 2L * 1024 * 1024 * 1024

    fun validateManifest(manifest: ProjectSyncManifest) {
        require(manifest.files.size <= MAX_FILES) { "Project contains too many files for one sync operation." }
        val paths = HashSet<String>(manifest.files.size)
        var total = 0L
        manifest.files.forEach { file ->
            require(isSafeRelativePath(file.relativePath)) { "Unsafe project path: ${file.relativePath}" }
            require(paths.add(file.relativePath)) { "Duplicate project path: ${file.relativePath}" }
            require(file.sizeBytes in 0..MAX_FILE_BYTES) { "File exceeds the per-file sync limit: ${file.relativePath}" }
            require(file.sha256.matches(SHA256_PATTERN)) { "Invalid SHA-256 for: ${file.relativePath}" }
            total = Math.addExact(total, file.sizeBytes)
            require(total <= MAX_TOTAL_BYTES) { "Project exceeds the total sync size limit." }
        }
    }

    /** Three-way comparison against the last successfully synchronized base snapshot. */
    fun plan(
        base: ProjectSyncManifest,
        local: ProjectSyncManifest,
        termux: ProjectSyncManifest
    ): List<ProjectSyncDecision> {
        validateManifest(base)
        validateManifest(local)
        validateManifest(termux)

        val baseByPath = base.files.associateBy { it.relativePath }
        val localByPath = local.files.associateBy { it.relativePath }
        val termuxByPath = termux.files.associateBy { it.relativePath }
        val allPaths = (baseByPath.keys + localByPath.keys + termuxByPath.keys).sorted()

        return allPaths.mapNotNull { path ->
            val before = baseByPath[path]
            val app = localByPath[path]
            val remote = termuxByPath[path]
            val action = when {
                sameContent(app, remote) -> ProjectSyncAction.NO_CHANGE
                before == null && app == null && remote != null -> ProjectSyncAction.IMPORT_FROM_TERMUX
                before == null && remote == null && app != null -> ProjectSyncAction.EXPORT_TO_TERMUX
                before == null && app != null && remote != null -> ProjectSyncAction.CONFLICT
                app == null && remote == null -> ProjectSyncAction.NO_CHANGE
                app == null && sameContent(before, remote) -> ProjectSyncAction.DELETE_TERMUX
                remote == null && sameContent(before, app) -> ProjectSyncAction.DELETE_LOCAL
                sameContent(before, app) -> ProjectSyncAction.IMPORT_FROM_TERMUX
                sameContent(before, remote) -> ProjectSyncAction.EXPORT_TO_TERMUX
                else -> ProjectSyncAction.CONFLICT
            }
            if (action == ProjectSyncAction.NO_CHANGE) null else ProjectSyncDecision(
                path,
                action,
                when (action) {
                    ProjectSyncAction.IMPORT_FROM_TERMUX -> "Only the Termux copy changed; import it after rechecking the destination."
                    ProjectSyncAction.EXPORT_TO_TERMUX -> "Only the app copy changed; export it after rechecking the destination."
                    ProjectSyncAction.DELETE_LOCAL -> "The Termux copy was deleted while the app still matches the base; review deleting the app copy."
                    ProjectSyncAction.DELETE_TERMUX -> "The app copy was deleted while Termux still matches the base; review deleting the Termux copy."
                    ProjectSyncAction.CONFLICT -> "Both copies changed, or a deletion conflicts with an edit. Never overwrite automatically."
                    ProjectSyncAction.NO_CHANGE -> "Both copies match."
                }
            )
        }
    }

    private fun sameContent(a: SyncFileSnapshot?, b: SyncFileSnapshot?): Boolean =
        a == null && b == null || (a != null && b != null && a.sha256 == b.sha256 && a.sizeBytes == b.sizeBytes)

    private fun isSafeRelativePath(path: String): Boolean {
        if (path.isBlank() || path.startsWith('/') || path.contains('\\') ||
            path.contains(':') || path.contains('\u0000')
        ) return false
        val segments = path.split('/')
        return segments.all { it.isNotEmpty() && it != "." && it != ".." }
    }

    private val SHA256_PATTERN = Regex("^[a-fA-F0-9]{64}$")
}
