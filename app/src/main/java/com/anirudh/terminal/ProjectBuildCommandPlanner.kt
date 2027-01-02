package com.anirudh.terminal

/**
 * Produces reviewable, argument-vector build plans for detected project types.
 *
 * This class deliberately does not launch processes, install dependencies, or invoke a
 * shell. A caller must show the exact executable/arguments to the user and obtain
 * explicit approval before handing a plan to a separately sandboxed runner.
 */
internal enum class ProjectBuildTask {
    TEST,
    BUILD
}

internal data class ProjectBuildCommandPlan(
    val projectType: String,
    val task: ProjectBuildTask,
    val executableCandidates: List<String>,
    val arguments: List<String>,
    val workingDirectory: String,
    val mayResolveNetworkDependencies: Boolean,
    val projectCodeMayAccessNetwork: Boolean,
    val runsProjectDefinedCode: Boolean,
    val requiresExplicitApproval: Boolean = true,
    val explanation: String
) {
    init {
        require(executableCandidates.isNotEmpty())
        require(executableCandidates.all { it.isNotBlank() && (it == "./gradlew" || ('/' !in it && '\\' !in it)) })
        require(arguments.isNotEmpty())
        require(arguments.none { it.contains('\u0000') })
        require(workingDirectory.isSafeRelativeDirectory())
    }
}

internal object ProjectBuildCommandPlanner {
    fun plan(
        profile: ProjectBuildProfile,
        task: ProjectBuildTask,
        availableFiles: Collection<String>,
        availableScripts: Set<String> = emptySet()
    ): ProjectBuildCommandPlan? {
        val files = availableFiles.map { it.replace('\\', '/').trimStart('/').lowercase() }.toSet()
        return when (profile.id) {
            "android-gradle" -> gradlePlan(profile.id, task, files, android = true)
            "gradle-jvm" -> gradlePlan(profile.id, task, files, android = false)
            "node" -> nodePlan(task, files, availableScripts)
            "python" -> pythonPlan(task, files)
            else -> null
        }
    }

    private fun gradlePlan(
        projectType: String,
        task: ProjectBuildTask,
        files: Set<String>,
        android: Boolean
    ): ProjectBuildCommandPlan? {
        // Never fall back to a system Gradle installation: wrapper version is project-pinned.
        if ("gradlew" !in files) return null
        val args = when {
            android && task == ProjectBuildTask.TEST ->
                listOf(":app:testDebugUnitTest", "--no-daemon", "--console=plain")
            android ->
                listOf(":app:assembleDebug", "--no-daemon", "--console=plain")
            task == ProjectBuildTask.TEST ->
                listOf("test", "--no-daemon", "--console=plain")
            else ->
                listOf("build", "--no-daemon", "--console=plain")
        }
        return ProjectBuildCommandPlan(
            projectType = projectType,
            task = task,
            executableCandidates = listOf("./gradlew"),
            arguments = args,
            workingDirectory = "",
            mayResolveNetworkDependencies = true,
            projectCodeMayAccessNetwork = true,
            runsProjectDefinedCode = true,
            explanation = "Uses the repository Gradle wrapper and may download declared dependencies. Review build scripts and dependency repositories first."
        )
    }

    private fun nodePlan(
        task: ProjectBuildTask,
        files: Set<String>,
        availableScripts: Set<String>
    ): ProjectBuildCommandPlan? {
        if ("package.json" !in files) return null
        val scriptName = if (task == ProjectBuildTask.TEST) "test" else "build"
        if (scriptName !in availableScripts) return null
        // npm scripts are arbitrary project code. The planner labels this explicitly;
        // it never installs packages and never selects a script without user review.
        val lockfiles = listOf("package-lock.json", "pnpm-lock.yaml", "yarn.lock").filter { it in files }
        if (lockfiles.size > 1) return null
        val lockfile = lockfiles.singleOrNull()
        val manager = when (lockfile) {
            "pnpm-lock.yaml" -> "pnpm"
            "yarn.lock" -> "yarn"
            else -> "npm"
        }
        val args = when (task) {
            ProjectBuildTask.TEST -> listOf("run", "test")
            ProjectBuildTask.BUILD -> listOf("run", "build")
        }
        return ProjectBuildCommandPlan(
            projectType = "node",
            task = task,
            executableCandidates = listOf(manager),
            arguments = args,
            workingDirectory = "",
            mayResolveNetworkDependencies = false,
            projectCodeMayAccessNetwork = true,
            runsProjectDefinedCode = true,
            explanation = "Runs a package.json script, which is project-defined code. Inspect the exact script before approving. No install command is included."
        )
    }

    private fun pythonPlan(
        task: ProjectBuildTask,
        files: Set<String>
    ): ProjectBuildCommandPlan? {
        if ("pyproject.toml" !in files && "requirements.txt" !in files) return null
        val args = when (task) {
            ProjectBuildTask.TEST -> listOf("-m", "pytest")
            ProjectBuildTask.BUILD -> return null
        }
        return ProjectBuildCommandPlan(
            projectType = "python",
            task = task,
            executableCandidates = listOf("python3", "python"),
            arguments = args,
            workingDirectory = "",
            mayResolveNetworkDependencies = false,
            projectCodeMayAccessNetwork = true,
            runsProjectDefinedCode = true,
            explanation = "Runs pytest using an already-installed Python environment. No packages are installed; tests are project code and require review."
        )
    }
}

/** Reject absolute paths, traversal, empty segments and platform-specific separators. */
private fun String.isSafeRelativeDirectory(): Boolean {
    if (isEmpty()) return true
    if (startsWith('/') || startsWith('\\') || contains(':') || contains('\u0000')) return false
    val normalized = replace('\\', '/')
    return normalized.split('/').all { it.isNotEmpty() && it != "." && it != ".." }
}
