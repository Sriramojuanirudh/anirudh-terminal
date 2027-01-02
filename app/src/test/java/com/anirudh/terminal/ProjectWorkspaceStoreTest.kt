package com.anirudh.terminal

import java.io.File
import java.io.IOException
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ProjectWorkspaceStoreTest {
    private lateinit var root: File
    private lateinit var store: ProjectWorkspaceStore

    @Before
    fun setUp() {
        root = Files.createTempDirectory("anirudh-workspace-test").toFile()
        store = ProjectWorkspaceStore(root)
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun createsProjectAndListsItsFiles() {
        store.createProject("hello-world")
        store.createFile("hello-world", "README.md")

        val entries = store.listEntries("hello-world")

        assertEquals(1, entries.size)
        assertEquals("README.md", entries.single().name)
        assertFalse(entries.single().isDirectory)
    }

    @Test
    fun createsNestedFoldersAndFiles() {
        store.createProject("demo")
        store.createDirectory("demo", "src/main")
        store.createFile("demo", "src/main/Main.kt")

        val entries = store.listEntries("demo", "src/main")

        assertEquals("Main.kt", entries.single().name)
    }

    @Test
    fun savesAndReadsUtf8Text() {
        store.createProject("notes")
        store.createFile("notes", "hello.txt")
        store.writeText("notes", "hello.txt", "Hello, తెలంగాణ 🌱")

        assertEquals("Hello, తెలంగాణ 🌱", store.readText("notes", "hello.txt"))
    }

    @Test
    fun rejectsPathTraversalOutsideProject() {
        store.createProject("safe")
        assertThrows(IOException::class.java) {
            store.createFile("safe", "../outside.txt")
        }
        assertFalse(File(root.parentFile, "outside.txt").exists())
    }

    @Test
    fun rejectsInvalidProjectNames() {
        assertThrows(IOException::class.java) { store.createProject("../escape") }
        assertThrows(IOException::class.java) { store.createProject("") }
    }

    @Test
    fun refusesOversizedWriteAndPreservesExistingContent() {
        store.createProject("bounded")
        store.createFile("bounded", "notes.txt")
        store.writeText("bounded", "notes.txt", "original")

        val oversized = "x".repeat(1024 * 1024 + 1)
        assertThrows(IOException::class.java) {
            store.writeText("bounded", "notes.txt", oversized)
        }

        assertEquals("original", store.readText("bounded", "notes.txt"))
    }

    @Test
    fun refusesToReadOversizedTextFile() {
        store.createProject("bounded")
        val file = store.createFile("bounded", "large.txt")
        Files.write(file.toPath(), ByteArray(1024 * 1024 + 1) { 'x'.code.toByte() })

        assertThrows(IOException::class.java) {
            store.readText("bounded", "large.txt")
        }
    }

    @Test
    fun refusesToOverwriteAnExistingFileDuringCreate() {
        store.createProject("demo")
        store.createFile("demo", "main.txt")

        assertThrows(IOException::class.java) {
            store.createFile("demo", "main.txt")
        }
        assertTrue(File(root, "demo/main.txt").isFile)
    }
}
