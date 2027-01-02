package com.anirudh.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProjectRuntimeInventoryTest {
    @Test fun detectsOnlyExecutablesPresentOnPath() {
        val available = setOf("/system/bin/java", "/app/bin/node", "/app/bin/python3")
        val result = ProjectRuntimeInventory.scan(
            listOf("/system/bin", "/app/bin").joinToString(File.pathSeparator)
        ) { it.absolutePath in available }

        fun status(tool: ProjectRuntimeTool) = result.single { it.tool == tool }
        assertTrue(status(ProjectRuntimeTool.JAVA).isAvailable)
        assertTrue(status(ProjectRuntimeTool.NODE).isAvailable)
        assertTrue(status(ProjectRuntimeTool.PYTHON3).isAvailable)
        assertFalse(status(ProjectRuntimeTool.JAVAC).isAvailable)
        assertFalse(status(ProjectRuntimeTool.GRADLE).isAvailable)
    }

    @Test fun pathOrderSelectsFirstMatchingExecutable() {
        val result = ProjectRuntimeInventory.scan(
            listOf("/first/bin", "/second/bin").joinToString(File.pathSeparator)
        ) { it.path == "/first/bin/git" || it.path == "/second/bin/git" }
        assertEquals("/first/bin/git", result.single { it.tool == ProjectRuntimeTool.GIT }.executablePath)
    }

    @Test fun ignoresBlankPathEntriesAndMissingPath() {
        val result = ProjectRuntimeInventory.scan(":/one/bin::/two/bin:") { false }
        assertTrue(result.all { !it.isAvailable })
        assertTrue(ProjectRuntimeInventory.scan(null).all { !it.isAvailable })
    }

    @Test fun boundsPathTraversalToConfiguredMaximum() {
        val directories = (0..ProjectRuntimeInventory.MAX_PATH_ENTRIES).map { "/path" + it }
        val unavailable = "/path" + ProjectRuntimeInventory.MAX_PATH_ENTRIES + "/node"
        val result = ProjectRuntimeInventory.scan(
            directories.joinToString(File.pathSeparator)
        ) { it.path == unavailable }
        assertFalse(result.single { it.tool == ProjectRuntimeTool.NODE }.isAvailable)
    }
}
