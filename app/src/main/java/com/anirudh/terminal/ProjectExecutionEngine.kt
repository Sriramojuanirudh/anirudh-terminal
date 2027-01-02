package com.anirudh.terminal

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicLong

internal enum class ProjectExecutionStatus {
    SUCCEEDED,
    FAILED,
    REJECTED,
    UNAVAILABLE,
    TIMED_OUT
}

internal enum class ProjectNetworkPolicy {
    DENY,
    ALLOW
}

internal data class ProjectExecutionApproval internal constructor(
    val planFingerprint: String,
    val networkPolicy: ProjectNetworkPolicy
) {
    companion object {
        /** Call only from the explicit review-and-approve UI action. */
        fun approve(
            plan: ProjectBuildCommandPlan,
            projectDirectory: File,
            resolvedExecutable: File,
            allowNetwork: Boolean
        ): ProjectExecutionApproval {
            val networkPolicy = if (allowNetwork) ProjectNetworkPolicy.ALLOW else ProjectNetworkPolicy.DENY
            return ProjectExecutionApproval(
                planFingerprint = plan.fingerprint(projectDirectory, resolvedExecutable, networkPolicy),
                networkPolicy = networkPolicy
            )
        }
    }
}

internal data class ProjectExecutionSpec(
    val executionId: Long,
    val projectDirectory: File,
    val workingDirectory: File,
    val executable: File,
    val arguments: List<String>,
    val networkPolicy: ProjectNetworkPolicy,
    val timeoutMillis: Long,
    val maxOutputChars: Int
)

internal data class ProjectBackendResult(
    val exitCode: Int,
    val summary: String
)

internal data class ProjectExecutionResult(
    val executionId: Long,
    val status: ProjectExecutionStatus,
    val exitCode: Int?,
    val output: String,
    val message: String
)

/**
 * Implementations MUST run commands in a separate, resource-limited sandbox.
 * They must enforce networkPolicy, terminate child processes on coroutine cancellation,
 * avoid shell interpretation, and never expose app-private files outside projectDirectory.
 *
 * The app deliberately ships no permissive ProcessBuilder implementation: Android's
 * ordinary app process is not a security boundary for untrusted build scripts.
 */
internal interface ProjectExecutionSandbox {
    val isAvailable: Boolean
    val supportsProcessIsolation: Boolean
    val supportsNetworkIsolation: Boolean
    val supportsFilesystemIsolation: Boolean

    suspend fun execute(
        spec: ProjectExecutionSpec,
        onOutput: (String) -> Unit
    ): ProjectBackendResult
}

internal class UnavailableProjectExecutionSandbox : ProjectExecutionSandbox {
    override val isAvailable = false
    override val supportsProcessIsolation = false
    override val supportsNetworkIsolation = false
    override val supportsFilesystemIsolation = false

    override suspend fun execute(
        spec: ProjectExecutionSpec,
        onOutput: (String) -> Unit
    ): ProjectBackendResult {
        throw UnsupportedOperationException("No isolated execution backend is installed.")
    }
}

/**
 * Fail-closed execution coordinator. It verifies approval, paths, executable selection,
 * sandbox guarantees, concurrency, timeout and output bounds before dispatching work.
 * This is orchestration only; an isolated backend is required for actual command execution.
 */
internal class ProjectExecutionEngine(
    workspaceRoot: File,
    private val sandbox: ProjectExecutionSandbox,
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
    private val maxOutputChars: Int = DEFAULT_MAX_OUTPUT_CHARS
) {
    private val root = workspaceRoot.canonicalFile
    private val executionLock = Mutex()
    private val nextExecutionId = AtomicLong(1L)

    init {
        require(timeoutMillis in 1_000L..MAX_TIMEOUT_MILLIS)
        require(maxOutputChars in 1..MAX_OUTPUT_CHARS)
    }

    suspend fun execute(
        projectDirectory: File,
        plan: ProjectBuildCommandPlan,
        resolvedExecutable: File,
        approval: ProjectExecutionApproval?,
        onOutput: (String) -> Unit = {}
    ): ProjectExecutionResult {
        val id = nextExecutionId.getAndIncrement()
        val output = BoundedExecutionOutput(maxOutputChars, onOutput)

        val validationError = validate(projectDirectory, plan, resolvedExecutable, approval)
        if (validationError != null) {
            return ProjectExecutionResult(id, ProjectExecutionStatus.REJECTED, null, output.value(), validationError)
        }
        if (!sandbox.isAvailable || !sandbox.supportsProcessIsolation ||
            !sandbox.supportsNetworkIsolation || !sandbox.supportsFilesystemIsolation
        ) {
            return ProjectExecutionResult(
                id, ProjectExecutionStatus.UNAVAILABLE, null, output.value(),
                "Execution is disabled until process, network and project-filesystem isolation are all available."
            )
        }
        if (!executionLock.tryLock()) {
            return ProjectExecutionResult(
                id, ProjectExecutionStatus.REJECTED, null, output.value(),
                "Another project task is already running. Wait for it to finish."
            )
        }

        try {
            val project = projectDirectory.canonicalFile
            val working = if (plan.workingDirectory.isBlank()) project
                else File(project, plan.workingDirectory).canonicalFile
            val spec = ProjectExecutionSpec(
                executionId = id,
                projectDirectory = project,
                workingDirectory = working,
                executable = resolvedExecutable.canonicalFile,
                arguments = plan.arguments.toList(),
                networkPolicy = approval!!.networkPolicy,
                timeoutMillis = timeoutMillis,
                maxOutputChars = maxOutputChars
            )
            return try {
                val backendResult = withContext(Dispatchers.IO) {
                    withTimeout(timeoutMillis) { sandbox.execute(spec, output::append) }
                }
                ProjectExecutionResult(
                    id,
                    if (backendResult.exitCode == 0) ProjectExecutionStatus.SUCCEEDED else ProjectExecutionStatus.FAILED,
                    backendResult.exitCode,
                    output.value(),
                    backendResult.summary.take(MAX_SUMMARY_CHARS)
                )
            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                ProjectExecutionResult(
                    id, ProjectExecutionStatus.TIMED_OUT, null, output.value(),
                    "Execution exceeded the configured time limit and was cancelled."
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                ProjectExecutionResult(
                    id, ProjectExecutionStatus.FAILED, null, output.value(),
                    (error.message ?: "Execution failed.").take(MAX_SUMMARY_CHARS)
                )
            }
        } finally {
            executionLock.unlock()
        }
    }

    private fun validate(
        projectDirectory: File,
        plan: ProjectBuildCommandPlan,
        resolvedExecutable: File,
        approval: ProjectExecutionApproval?
    ): String? {
        if (!plan.requiresExplicitApproval || approval == null) return "Explicit approval is required."
        if (approval.planFingerprint != plan.fingerprint(projectDirectory, resolvedExecutable, approval.networkPolicy)) {
            return "Approval does not match this command plan and executable."
        }
        if (!projectDirectory.exists() || !projectDirectory.isDirectory) return "Project directory does not exist."
        val project = runCatching { projectDirectory.canonicalFile }.getOrNull()
            ?: return "Project directory could not be resolved."
        if (!isInside(root, project) || project == root) return "Project directory is outside the app project workspace."
        val working = runCatching {
            if (plan.workingDirectory.isBlank()) project else File(project, plan.workingDirectory).canonicalFile
        }.getOrNull() ?: return "Working directory could not be resolved."
        if (!isInside(project, working) || !working.isDirectory) return "Working directory is outside the selected project."
        if (plan.executableCandidates.none { it == "./gradlew" || it == resolvedExecutable.name }) {
            return "Resolved executable is not one of the planned candidates."
        }
        val executable = runCatching { resolvedExecutable.canonicalFile }.getOrNull()
            ?: return "Executable path could not be resolved."
        if (!executable.isFile || !executable.canExecute()) return "Selected executable is not an executable file."
        if (plan.executableCandidates.contains("./gradlew") &&
            (!isInside(project, executable) || executable.name != "gradlew")
        ) return "The Gradle wrapper must be inside the selected project."
        if (plan.arguments.isEmpty() || plan.arguments.any { it.contains('\u0000') }) {
            return "Command arguments are invalid."
        }
        return null
    }

    private fun isInside(base: File, candidate: File): Boolean {
        val basePath = base.canonicalPath
        val candidatePath = candidate.canonicalPath
        return candidatePath == basePath || candidatePath.startsWith(basePath + File.separator)
    }

    private class BoundedExecutionOutput(
        private val limit: Int,
        private val downstream: (String) -> Unit
    ) {
        private val lock = Any()
        private val buffer = StringBuilder()
        private var truncated = false

        fun append(chunk: String) {
            if (chunk.isEmpty()) return
            val accepted = synchronized(lock) {
                val remaining = limit - buffer.length
                if (remaining <= 0) {
                    truncated = true
                    ""
                } else {
                    val part = chunk.take(remaining)
                    buffer.append(part)
                    if (part.length < chunk.length) truncated = true
                    part
                }
            }
            if (accepted.isNotEmpty()) runCatching { downstream(accepted) }
        }

        fun value(): String = synchronized(lock) {
            buffer.toString() + if (truncated) "\n[output truncated]" else ""
        }
    }

    private companion object {
        const val DEFAULT_TIMEOUT_MILLIS = 5 * 60 * 1000L
        const val MAX_TIMEOUT_MILLIS = 15 * 60 * 1000L
        const val DEFAULT_MAX_OUTPUT_CHARS = 128 * 1024
        const val MAX_OUTPUT_CHARS = 512 * 1024
        const val MAX_SUMMARY_CHARS = 2_000
    }
}

private fun ProjectBuildCommandPlan.fingerprint(
    projectDirectory: File,
    resolvedExecutable: File,
    networkPolicy: ProjectNetworkPolicy
): String {
    val canonical = listOf(
        projectType,
        task.name,
        executableCandidates.joinToString("\u0001"),
        arguments.joinToString("\u0001"),
        workingDirectory,
        mayResolveNetworkDependencies.toString(),
        projectCodeMayAccessNetwork.toString(),
        runsProjectDefinedCode.toString(),
        requiresExplicitApproval.toString(),
        networkPolicy.name,
        runCatching { projectDirectory.canonicalPath }.getOrDefault(projectDirectory.absolutePath),
        runCatching { resolvedExecutable.canonicalPath }.getOrDefault(resolvedExecutable.absolutePath)
    ).joinToString("\u0000")
    return MessageDigest.getInstance("SHA-256")
        .digest(canonical.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
}
