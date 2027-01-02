package com.anirudh.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectBuildDetectorTest {
    @Test
    fun detectsAndroidGradleProjectBeforeGenericGradle() {
        val profile = ProjectBuildDetector.detect(
            listOf("settings.gradle.kts", "app/build.gradle.kts", "gradlew")
        )
        assertEquals("android-gradle", profile.id)
        assertTrue(profile.detectedFiles.contains("app/build.gradle.kts"))
        assertFalse(profile.executionAvailable)
    }

    @Test
    fun detectsNodeProjectAndLockfile() {
        val profile = ProjectBuildDetector.detect(listOf("package.json", "pnpm-lock.yaml"))
        assertEquals("node", profile.id)
        assertTrue(profile.detectedFiles.contains("pnpm-lock.yaml"))
    }

    @Test
    fun detectsPythonProject() {
        val profile = ProjectBuildDetector.detect(listOf("pyproject.toml", "src/main.py"))
        assertEquals("python", profile.id)
    }

    @Test
    fun detectsStaticWebProject() {
        assertEquals("static-web", ProjectBuildDetector.detect(listOf("index.html", "styles.css")).id)
    }

    @Test
    fun unknownProjectGetsSafeNextSteps() {
        val profile = ProjectBuildDetector.detect(listOf("notes.txt"))
        assertEquals("unknown", profile.id)
        assertTrue(profile.suggestedNextSteps.isNotEmpty())
        assertFalse(profile.executionAvailable)
    }

    @Test
    fun nestedGradleAndroidModuleIsDetected() {
        val profile = ProjectBuildDetector.detect(
            listOf("settings.gradle", "app/build.gradle", "app/src/main/AndroidManifest.xml")
        )
        assertEquals("android-gradle", profile.id)
    }
}
