package com.anirudh.terminal

import java.io.File
import java.io.IOException
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupRestorePlanBuilderTest {
    @Test
    fun mapsOnlySupportedProjectTerminalAndLearningEntries() {
        val root = Files.createTempDirectory("backup-restore-plan").toFile()
        val stage = File(root, "stage").apply { mkdirs() }
        val appFiles = File(root, "app-files").apply { mkdirs() }
        try {
            File(stage, "projects/demo").apply { mkdirs() }
            File(stage, "projects/demo/main.kt").writeText("fun main() = Unit")
            File(stage, "terminal/bin").apply { mkdirs() }
            File(stage, "terminal/bin/tool").writeText("tool")
            File(stage, "terminal/.mkshrc").writeText("export READY=1")
            File(stage, "learning/terminal_learning_profileA.xml").apply {
                parentFile!!.mkdirs()
                writeText("<map/>")
            }

            val plan = BackupRestorePlanBuilder.build(stage, appFiles)

            assertEquals(setOf("projects", "bin", ".mkshrc"), plan.files.map { it.target.name }.toSet())
            assertEquals(listOf("terminal_learning_profileA"), plan.preferences.map { it.name })
            assertTrue(plan.files.any { it.source?.resolve("demo/main.kt")?.isFile == true })
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun leavesTopLevelTargetsAbsentFromBackupOutOfRestorePlan() {
        val root = Files.createTempDirectory("backup-restore-merge").toFile()
        val stage = File(root, "stage").apply { mkdirs() }
        val appFiles = File(root, "app-files").apply { mkdirs() }
        try {
            File(stage, "projects/only-backup.txt").apply {
                parentFile!!.mkdirs()
                writeText("backup")
            }

            val plan = BackupRestorePlanBuilder.build(stage, appFiles)

            assertEquals(1, plan.files.size)
            assertTrue(plan.preferences.isEmpty())
            assertEquals("projects", plan.files.single().target.name)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun rejectsUnsupportedStagedPreferenceFiles() {
        val root = Files.createTempDirectory("backup-restore-invalid").toFile()
        val stage = File(root, "stage").apply { mkdirs() }
        try {
            File(stage, "learning/not_allowed.xml").apply {
                parentFile!!.mkdirs()
                writeText("<map/>")
            }
            assertThrows(IOException::class.java) {
                BackupRestorePlanBuilder.build(stage, File(root, "app-files"))
            }
        } finally {
            root.deleteRecursively()
        }
    }
}
