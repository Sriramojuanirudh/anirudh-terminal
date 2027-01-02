package com.anirudh.terminal

import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

internal data class WorkspaceEntry(
    val name: String,
    val relativePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long
)

/**
 * App-private project storage shared by the terminal and workspace UI.
 * All paths are canonicalized and constrained to the workspace root.
 */
internal class ProjectWorkspaceStore(rootDirectory: File) {
    private val root = rootDirectory.canonicalFile

    init {
        if (!root.exists() && !root.mkdirs()) {
            throw IOException("Unable to create the project workspace.")
        }
        if (!root.isDirectory) throw IOException("Project workspace is not a directory.")
    }

    fun rootPath(): String = root.absolutePath

    fun listProjects(): List<String> = (root.listFiles() ?: emptyArray())
        .filter { it.isDirectory && isInside(root, it.canonicalFile) && PROJECT_NAME.matches(it.name) }
        .map { it.name }
        .sortedBy { it.lowercase() }

    fun createProject(name: String): File {
        validateName(name)
        val project = resolve(name)
        if (!project.mkdir()) throw IOException("A project with that name already exists.")
        return project
    }

    fun listEntries(projectName: String, relativeDirectory: String = ""): List<WorkspaceEntry> {
        val project = resolveProject(projectName)
        val directory = resolveInside(project, relativeDirectory)
        if (!directory.exists() || !directory.isDirectory) {
            throw IOException("The selected folder does not exist.")
        }
        return (directory.listFiles() ?: throw IOException("Unable to read this folder."))
            .mapNotNull { child ->
                val safeChild = child.canonicalFile
                if (!isInside(project, safeChild)) return@mapNotNull null
                WorkspaceEntry(
                    name = child.name,
                    relativePath = project.toPath().relativize(child.toPath()).toString(),
                    isDirectory = child.isDirectory,
                    sizeBytes = if (child.isFile) child.length() else 0L,
                    lastModified = child.lastModified()
                )
            }
            .sortedWith(compareByDescending<WorkspaceEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    /**
     * Returns a bounded recursive file inventory for project tooling and build detection.
     * Symlinks escaping the project are excluded by listEntries canonical-path checks.
     */
    fun listProjectFilePaths(
        projectName: String,
        maxEntries: Int = 1000,
        maxDepth: Int = 8
    ): List<String> {
        if (maxEntries !in 1..10_000 || maxDepth !in 0..16) {
            throw IOException("Invalid project inventory limits.")
        }
        val directories = java.util.ArrayDeque<Pair<String, Int>>()
        val files = mutableListOf<String>()
        directories.addLast("" to 0)
        var visited = 0
        while (directories.isNotEmpty() && visited < maxEntries) {
            val (directory, depth) = directories.removeFirst()
            for (entry in listEntries(projectName, directory)) {
                visited++
                if (visited > maxEntries) break
                if (entry.isDirectory) {
                    if (depth < maxDepth) directories.addLast(entry.relativePath to depth + 1)
                } else {
                    files += entry.relativePath
                }
            }
        }
        return files
    }

    fun createDirectory(projectName: String, relativePath: String): File {
        val target = resolveProject(projectName).let { resolveInside(it, relativePath) }
        if (!target.mkdirs()) throw IOException("Folder could not be created.")
        return target
    }

    fun createFile(projectName: String, relativePath: String): File {
        val target = resolveProject(projectName).let { resolveInside(it, relativePath) }
        val parent = target.parentFile ?: throw IOException("Invalid file path.")
        if (!parent.isDirectory) throw IOException("Create the parent folder first.")
        if (!target.createNewFile()) throw IOException("A file with that name already exists.")
        return target
    }

    fun readText(projectName: String, relativePath: String): String {
        val file = resolveProject(projectName).let { resolveInside(it, relativePath) }
        if (!file.isFile) throw IOException("The selected item is not a file.")
        if (file.length() > MAX_TEXT_FILE_BYTES) throw IOException("This file is too large for the text editor.")
        return file.readText(Charsets.UTF_8)
    }

    fun writeText(projectName: String, relativePath: String, content: String) {
        val project = resolveProject(projectName)
        val target = resolveInside(project, relativePath)
        if (!target.isFile) throw IOException("The selected file no longer exists.")
        val bytes = content.toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_TEXT_FILE_BYTES) throw IOException("Text files are limited to 1 MiB.")
        val temporary = Files.createTempFile(target.parentFile.toPath(), ".anirudh-", ".tmp")
        try {
            Files.write(temporary, bytes)
            try {
                Files.move(temporary, target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary, target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    private fun resolveProject(projectName: String): File {
        validateName(projectName)
        val project = resolve(projectName)
        if (!project.isDirectory || !isInside(root, project)) {
            throw IOException("Project does not exist.")
        }
        return project
    }

    private fun resolveInside(base: File, relativePath: String): File {
        if (relativePath.isBlank()) return base
        if (relativePath.startsWith("/") || relativePath.startsWith("\\") ||
            relativePath.contains('\u0000')) {
            throw IOException("Invalid workspace path.")
        }
        val target = File(base, relativePath).canonicalFile
        if (!isInside(base, target) || target == base) {
            throw IOException("Workspace paths cannot escape the selected project.")
        }
        return target
    }

    private fun resolve(name: String): File {
        val target = File(root, name).canonicalFile
        if (!isInside(root, target)) throw IOException("Invalid project path.")
        return target
    }

    private fun isInside(base: File, candidate: File): Boolean {
        val basePath = base.canonicalPath
        val candidatePath = candidate.canonicalPath
        return candidatePath == basePath || candidatePath.startsWith(basePath + File.separator)
    }

    private fun validateName(name: String) {
        if (!PROJECT_NAME.matches(name) || name == "." || name == "..") {
            throw IOException("Use 1–40 letters, numbers, spaces, dots, underscores or hyphens for names.")
        }
    }

    private companion object {
        const val MAX_TEXT_FILE_BYTES = 1024 * 1024
        val PROJECT_NAME = Regex("^[A-Za-z0-9][A-Za-z0-9 ._-]{0,39}$")
    }
}
