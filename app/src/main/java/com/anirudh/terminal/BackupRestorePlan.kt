package com.anirudh.terminal

import java.io.File
import java.io.IOException
import java.nio.file.Files

/**
 * Converts a verified private staging tree into a bounded restore plan.
 * A present top-level directory is restored as a complete directory replacement.
 * Top-level roots absent from the archive are left untouched. Learning preferences
 * are restored individually, so preference files absent from the archive remain unchanged.
 */
internal data class BackupRestorePlan(
    val files: List<RestoreFileReplacement>,
    val preferences: List<RestorePreferenceReplacement>
)

internal object BackupRestorePlanBuilder {
    private val allowedRootNames = setOf("projects", "terminal", "learning")
    private val allowedTerminalNames = setOf(".mkshrc", "bin", ".config", ".local")

    fun build(stageDirectory: File, appFilesRoot: File): BackupRestorePlan {
        if (Files.isSymbolicLink(stageDirectory.toPath()) || !stageDirectory.isDirectory) {
            throw IOException("Restore staging directory is unavailable or unsafe.")
        }
        val stage = stageDirectory.canonicalFile
        val children = stage.listFiles() ?: throw IOException("Could not read restore staging directory.")
        if (children.any { it.name !in allowedRootNames }) {
            throw IOException("Restore staging contains an unsupported top-level entry.")
        }

        val files = mutableListOf<RestoreFileReplacement>()
        val preferences = mutableListOf<RestorePreferenceReplacement>()
        val projects = safeChild(stage, "projects")
        if (projects.exists()) {
            if (!projects.isDirectory) throw IOException("Staged Projects entry is not a directory.")
            files += RestoreFileReplacement(projects, File(appFilesRoot, "projects"))
        }

        val terminal = safeChild(stage, "terminal")
        if (terminal.exists()) {
            if (!terminal.isDirectory) throw IOException("Staged Terminal entry is not a directory.")
            val terminalChildren = terminal.listFiles()
                ?: throw IOException("Could not read staged terminal configuration.")
            terminalChildren.sortedBy { it.name }.forEach { child ->
                if (child.name !in allowedTerminalNames) {
                    throw IOException("Backup contains unsupported terminal configuration.")
                }
                val safe = safeChild(terminal, child.name)
                if (safe.exists()) {
                    files += RestoreFileReplacement(safe, File(appFilesRoot, child.name))
                }
            }
        }

        val learning = safeChild(stage, "learning")
        if (learning.exists()) {
            if (!learning.isDirectory) throw IOException("Staged Learning entry is not a directory.")
            val learningFiles = learning.listFiles()
                ?: throw IOException("Could not read staged learning progress.")
            learningFiles.sortedBy { it.name }.forEach { file ->
                val safe = safeChild(learning, file.name)
                if (!safe.isFile || !file.name.endsWith(".xml")) {
                    throw IOException("Backup contains an invalid learning preference file.")
                }
                val preferenceName = file.name.removeSuffix(".xml")
                if (!SharedPreferencesRestoreCodec.isRestorablePreferenceName(preferenceName)) {
                    throw IOException("Backup contains an unsupported learning preference.")
                }
                preferences += RestorePreferenceReplacement(preferenceName, safe)
            }
        }

        if (files.isEmpty() && preferences.isEmpty()) {
            throw IOException("The verified backup contains no restorable project, terminal or learning data.")
        }
        return BackupRestorePlan(files, preferences)
    }

    private fun safeChild(root: File, name: String): File {
        val candidate = File(root, name).absoluteFile
        var current: File? = candidate
        while (current != null && current != root) {
            if (Files.isSymbolicLink(current.toPath())) {
                throw IOException("Symbolic links are not allowed in restore staging.")
            }
            current = current.parentFile
        }
        if (current != root) throw IOException("Restore staging path escapes its root.")
        val canonical = candidate.canonicalFile
        if (canonical == root || !canonical.toPath().startsWith(root.toPath())) {
            throw IOException("Restore staging path escapes its root.")
        }
        return canonical
    }
}
