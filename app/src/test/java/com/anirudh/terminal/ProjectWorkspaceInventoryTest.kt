package com.anirudh.terminal

import java.io.IOException
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectWorkspaceInventoryTest {
    @Test
    fun inventoryFindsNestedBuildFiles() {
        val root = Files.createTempDirectory("project-inventory").toFile()
        try {
            val store = ProjectWorkspaceStore(root)
            store.createProject("sample")
            store.createDirectory("sample", "app")
            store.createFile("sample", "app/build.gradle.kts")
            store.createFile("sample", "README.md")

            val files = store.listProjectFilePaths("sample")
            assertTrue(files.contains("app/build.gradle.kts"))
            assertTrue(files.contains("README.md"))
            assertEquals("android-gradle", ProjectBuildDetector.detect(files).id)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun inventoryRejectsUnboundedCallerLimits() {
        val root = Files.createTempDirectory("project-inventory-limits").toFile()
        try {
            val store = ProjectWorkspaceStore(root)
            store.createProject("sample")
            assertThrows(IOException::class.java) {
                store.listProjectFilePaths("sample", maxEntries = 0)
            }
            assertThrows(IOException::class.java) {
                store.listProjectFilePaths("sample", maxDepth = 17)
            }
        } finally {
            root.deleteRecursively()
        }
    }
}
