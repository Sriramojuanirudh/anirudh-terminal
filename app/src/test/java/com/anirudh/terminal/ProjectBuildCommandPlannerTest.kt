package com.anirudh.terminal

import org.junit.Assert.*
import org.junit.Test

class ProjectBuildCommandPlannerTest {
    private fun profile(id: String) = ProjectBuildProfile(
        id = id,
        title = id,
        detectedFiles = emptyList(),
        suggestedNextSteps = emptyList()
    )

    @Test fun androidUsesProjectWrapperAndSpecificTasks() {
        val files = listOf("gradlew", "settings.gradle.kts", "app/build.gradle.kts")
        val test = ProjectBuildCommandPlanner.plan(profile("android-gradle"), ProjectBuildTask.TEST, files)
        val build = ProjectBuildCommandPlanner.plan(profile("android-gradle"), ProjectBuildTask.BUILD, files)

        assertEquals(listOf("./gradlew"), test?.executableCandidates)
        assertEquals(":app:testDebugUnitTest", test?.arguments?.first())
        assertEquals(":app:assembleDebug", build?.arguments?.first())
        assertTrue(test?.requiresExplicitApproval == true)
        assertTrue(test?.mayResolveNetworkDependencies == true)
    }

    @Test fun gradleDoesNotFallBackToUnpinnedSystemInstallation() {
        assertNull(
            ProjectBuildCommandPlanner.plan(
                profile("gradle-jvm"), ProjectBuildTask.BUILD,
                listOf("build.gradle.kts", "settings.gradle.kts")
            )
        )
    }

    @Test fun nodePrefersLockfileManagerAndNeverAddsInstall() {
        val plan = ProjectBuildCommandPlanner.plan(
            profile("node"), ProjectBuildTask.TEST,
            listOf("package.json", "pnpm-lock.yaml"),
            availableScripts = setOf("test", "build")
        )

        assertEquals(listOf("pnpm"), plan?.executableCandidates)
        assertEquals(listOf("run", "test"), plan?.arguments)
        assertTrue(plan?.runsProjectDefinedCode == true)
        assertFalse(plan?.arguments?.any { it == "install" } == true)
    }

    @Test fun nodeTaskMustExistInPackageScripts() {
        assertNull(
            ProjectBuildCommandPlanner.plan(
                profile("node"), ProjectBuildTask.TEST,
                listOf("package.json"),
                availableScripts = setOf("build")
            )
        )
    }

    @Test fun conflictingNodeLockfilesRequireManualResolution() {
        assertNull(
            ProjectBuildCommandPlanner.plan(
                profile("node"), ProjectBuildTask.TEST,
                listOf("package.json", "package-lock.json", "pnpm-lock.yaml"),
                availableScripts = setOf("test")
            )
        )
    }

    @Test fun pythonOnlyPlansTestsAndDoesNotInstallDependencies() {
        val plan = ProjectBuildCommandPlanner.plan(
            profile("python"), ProjectBuildTask.TEST, listOf("pyproject.toml")
        )
        assertEquals(listOf("-m", "pytest"), plan?.arguments)
        assertFalse(plan?.mayResolveNetworkDependencies == true)
        assertTrue(plan?.projectCodeMayAccessNetwork == true)
        assertNull(
            ProjectBuildCommandPlanner.plan(
                profile("python"), ProjectBuildTask.BUILD, listOf("pyproject.toml")
            )
        )
    }

    @Test fun unsupportedProjectTypesHaveNoExecutionPlan() {
        assertNull(
            ProjectBuildCommandPlanner.plan(
                profile("static-web"), ProjectBuildTask.BUILD, listOf("index.html")
            )
        )
    }
}
