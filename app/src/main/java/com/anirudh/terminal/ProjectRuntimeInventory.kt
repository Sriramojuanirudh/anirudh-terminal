package com.anirudh.terminal

import java.io.File

internal enum class ProjectRuntimeTool(val commandName: String, val displayName: String) {
    JAVA("java", "Java runtime"), JAVAC("javac", "Java compiler"), GRADLE("gradle", "Gradle"),
    NODE("node", "Node.js"), NPM("npm", "npm"), PNPM("pnpm", "pnpm"), YARN("yarn", "Yarn"),
    PYTHON3("python3", "Python 3"), PYTHON("python", "Python"), PYTEST("pytest", "pytest"),
    GIT("git", "Git"), CLANG("clang", "Clang"), CMAKE("cmake", "CMake"), MAKE("make", "Make")
}

internal data class ProjectRuntimeAvailability(
    val tool: ProjectRuntimeTool,
    val executablePath: String?
) {
    val isAvailable: Boolean get() = executablePath != null
}

/**
 * Read-only PATH inventory for the Android app's local environment.
 * It checks candidate files only: no version commands, package installation, process
 * execution, native-library loading, or ABI-compatibility claims.
 */
internal object ProjectRuntimeInventory {
    const val MAX_PATH_ENTRIES = 64

    fun scan(
        pathValue: String?,
        isExecutable: (File) -> Boolean = { it.isFile && it.canExecute() }
    ): List<ProjectRuntimeAvailability> {
        val pathDirectories = pathValue.orEmpty()
            .split(File.pathSeparator)
            .asSequence()
            .filter { it.isNotBlank() }
            .take(MAX_PATH_ENTRIES)
            .map(::File)
            .toList()

        return ProjectRuntimeTool.values().map { tool ->
            val match = pathDirectories.firstNotNullOfOrNull { directory ->
                File(directory, tool.commandName)
                    .takeIf(isExecutable)
                    ?.absoluteFile
                    ?.normalize()
                    ?.path
            }
            ProjectRuntimeAvailability(tool, match)
        }
    }
}
