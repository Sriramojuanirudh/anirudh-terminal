package com.anirudh.terminal

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ProjectExecutionEngineTest {
    private class FakeSandbox(
        override val isAvailable: Boolean = true,
        override val supportsProcessIsolation: Boolean = true,
        override val supportsNetworkIsolation: Boolean = true,
        override val supportsFilesystemIsolation: Boolean = true,
        private val result: ProjectBackendResult = ProjectBackendResult(0, "Completed")
    ) : ProjectExecutionSandbox {
        var received: ProjectExecutionSpec? = null
        var outputText: String = "build output"

        override suspend fun execute(
            spec: ProjectExecutionSpec,
            onOutput: (String) -> Unit
        ): ProjectBackendResult {
            received = spec
            onOutput(outputText)
            return result
        }
    }

    private data class Fixture(
        val root: File,
        val project: File,
        val executable: File,
        val plan: ProjectBuildCommandPlan
    )

    private fun fixture(): Fixture {
        val root = Files.createTempDirectory("anirudh-projects").toFile()
        val project = File(root, "demo").apply { mkdirs() }
        val executable = File(project, "gradlew").apply {
            writeText("#!/system/bin/sh\n")
            setExecutable(true)
        }
        val plan = ProjectBuildCommandPlan(
            projectType = "android-gradle",
            task = ProjectBuildTask.BUILD,
            executableCandidates = listOf("./gradlew"),
            arguments = listOf(":app:assembleDebug", "--no-daemon"),
            workingDirectory = "",
            mayResolveNetworkDependencies = true,
            projectCodeMayAccessNetwork = true,
            runsProjectDefinedCode = true,
            explanation = "Test plan"
        )
        return Fixture(root, project, executable, plan)
    }

    @Test fun rejectsMissingApproval() = runBlocking {
        val f = fixture()
        val result = ProjectExecutionEngine(f.root, FakeSandbox())
            .execute(f.project, f.plan, f.executable, null)
        assertEquals(ProjectExecutionStatus.REJECTED, result.status)
    }

    @Test fun rejectsApprovalForDifferentPlan() = runBlocking {
        val f = fixture()
        val other = f.plan.copy(arguments = listOf("clean"))
        val result = ProjectExecutionEngine(f.root, FakeSandbox())
            .execute(f.project, f.plan, f.executable, ProjectExecutionApproval.approve(other, f.project, f.executable, false))
        assertEquals(ProjectExecutionStatus.REJECTED, result.status)
    }

    @Test fun rejectsApprovalBoundToDifferentExecutablePath() = runBlocking {
        val f = fixture()
        val alternate = File(f.project, "alternate").apply { writeText("x"); setExecutable(true) }
        val result = ProjectExecutionEngine(f.root, FakeSandbox())
            .execute(
                f.project, f.plan, f.executable,
                ProjectExecutionApproval.approve(f.plan, f.project, alternate, false)
            )
        assertEquals(ProjectExecutionStatus.REJECTED, result.status)
    }

    @Test fun rejectsApprovalWhoseNetworkPolicyWasChanged() = runBlocking {
        val f = fixture()
        val approval = ProjectExecutionApproval.approve(f.plan, f.project, f.executable, false)
        val altered = approval.copy(networkPolicy = ProjectNetworkPolicy.ALLOW)
        val result = ProjectExecutionEngine(f.root, FakeSandbox())
            .execute(f.project, f.plan, f.executable, altered)
        assertEquals(ProjectExecutionStatus.REJECTED, result.status)
    }

    @Test fun rejectsApprovalReusedForAnotherProject() = runBlocking {
        val f = fixture()
        val secondProject = File(f.root, "second").apply { mkdirs() }
        val npm = File(f.root, "npm").apply { writeText("#!/system/bin/sh\\n"); setExecutable(true) }
        val nodePlan = f.plan.copy(
            projectType = "node",
            executableCandidates = listOf("npm"),
            arguments = listOf("run", "test")
        )
        val approval = ProjectExecutionApproval.approve(nodePlan, f.project, npm, false)
        val result = ProjectExecutionEngine(f.root, FakeSandbox())
            .execute(secondProject, nodePlan, npm, approval)
        assertEquals(ProjectExecutionStatus.REJECTED, result.status)
    }

    @Test fun rejectsProjectOutsideWorkspace() = runBlocking {
        val f = fixture()
        val outside = Files.createTempDirectory("outside-project").toFile()
        val executable = File(outside, "gradlew").apply { writeText("x"); setExecutable(true) }
        val result = ProjectExecutionEngine(f.root, FakeSandbox())
            .execute(outside, f.plan, executable, ProjectExecutionApproval.approve(f.plan, outside, executable, false))
        assertEquals(ProjectExecutionStatus.REJECTED, result.status)
    }

    @Test fun rejectsExecutableOutsideProjectForGradleWrapper() = runBlocking {
        val f = fixture()
        val outside = Files.createTempFile("fake-gradle", ".sh").toFile().apply { setExecutable(true) }
        val result = ProjectExecutionEngine(f.root, FakeSandbox())
            .execute(f.project, f.plan, outside, ProjectExecutionApproval.approve(f.plan, f.project, outside, false))
        assertEquals(ProjectExecutionStatus.REJECTED, result.status)
    }

    @Test fun failsClosedWhenSandboxIsUnavailable() = runBlocking {
        val f = fixture()
        val sandbox = FakeSandbox(isAvailable = false)
        val result = ProjectExecutionEngine(f.root, sandbox)
            .execute(f.project, f.plan, f.executable, ProjectExecutionApproval.approve(f.plan, f.project, f.executable, false))
        assertEquals(ProjectExecutionStatus.UNAVAILABLE, result.status)
        assertNull(sandbox.received)
    }

    @Test fun rejectsSandboxWithoutFilesystemIsolation() = runBlocking {
        val f = fixture()
        val sandbox = FakeSandbox(supportsFilesystemIsolation = false)
        val result = ProjectExecutionEngine(f.root, sandbox)
            .execute(f.project, f.plan, f.executable, ProjectExecutionApproval.approve(f.plan, f.project, f.executable, false))
        assertEquals(ProjectExecutionStatus.UNAVAILABLE, result.status)
    }

    @Test fun rejectsSandboxWithoutNetworkIsolation() = runBlocking {
        val f = fixture()
        val sandbox = FakeSandbox(supportsNetworkIsolation = false)
        val result = ProjectExecutionEngine(f.root, sandbox)
            .execute(f.project, f.plan, f.executable, ProjectExecutionApproval.approve(f.plan, f.project, f.executable, false))
        assertEquals(ProjectExecutionStatus.UNAVAILABLE, result.status)
    }

    @Test fun successfulBackendReceivesExactArgumentsAndNetworkDenial() = runBlocking {
        val f = fixture()
        val sandbox = FakeSandbox()
        val result = ProjectExecutionEngine(f.root, sandbox)
            .execute(f.project, f.plan, f.executable, ProjectExecutionApproval.approve(f.plan, f.project, f.executable, false))
        assertEquals(ProjectExecutionStatus.SUCCEEDED, result.status)
        assertEquals(f.plan.arguments, sandbox.received?.arguments)
        assertEquals(ProjectNetworkPolicy.DENY, sandbox.received?.networkPolicy)
        assertEquals("build output", result.output)
    }

    @Test fun nonZeroExitCodeIsFailure() = runBlocking {
        val f = fixture()
        val result = ProjectExecutionEngine(
            f.root, FakeSandbox(result = ProjectBackendResult(17, "Build failed"))
        ).execute(f.project, f.plan, f.executable, ProjectExecutionApproval.approve(f.plan, f.project, f.executable, true))
        assertEquals(ProjectExecutionStatus.FAILED, result.status)
        assertEquals(17, result.exitCode)
    }

    @Test fun outputIsBounded() = runBlocking {
        val f = fixture()
        val sandbox = FakeSandbox().apply { outputText = "x".repeat(500) }
        val result = ProjectExecutionEngine(f.root, sandbox, maxOutputChars = 64)
            .execute(f.project, f.plan, f.executable, ProjectExecutionApproval.approve(f.plan, f.project, f.executable, false))
        assertTrue(result.output.startsWith("x".repeat(64)))
        assertTrue(result.output.contains("[output truncated]"))
    }

    @Test fun timeoutIsReported() = runBlocking {
        val f = fixture()
        val sandbox = object : ProjectExecutionSandbox {
            override val isAvailable = true
            override val supportsProcessIsolation = true
            override val supportsNetworkIsolation = true
            override val supportsFilesystemIsolation = true
            override suspend fun execute(spec: ProjectExecutionSpec, onOutput: (String) -> Unit): ProjectBackendResult {
                delay(5_000)
                return ProjectBackendResult(0, "too late")
            }
        }
        val result = ProjectExecutionEngine(f.root, sandbox, timeoutMillis = 1_000)
            .execute(f.project, f.plan, f.executable, ProjectExecutionApproval.approve(f.plan, f.project, f.executable, false))
        assertEquals(ProjectExecutionStatus.TIMED_OUT, result.status)
    }
}
