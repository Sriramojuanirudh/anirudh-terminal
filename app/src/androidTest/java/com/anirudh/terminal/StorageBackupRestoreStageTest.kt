package com.anirudh.terminal

import java.io.File
import java.io.IOException
import java.util.UUID
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageBackupRestoreStageTest {
    @Test
    fun discardRemovesOnlyTheRequestedStage() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val parent = File(context.noBackupFilesDir, "restore-staging")
        val stageId = UUID.randomUUID().toString()
        val stage = File(parent, stageId)
        val sibling = File(parent, UUID.randomUUID().toString())
        assertTrue(stage.mkdirs())
        assertTrue(sibling.mkdirs())
        File(stage, "staged.txt").writeText("temporary")
        File(sibling, "keep.txt").writeText("keep")

        StorageBackupManager(context).discardRestoreStage(stageId)

        assertFalse(stage.exists())
        assertTrue(File(sibling, "keep.txt").exists())
        sibling.deleteRecursively()
    }

    @Test
    fun discardRejectsTraversalIdentifier() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext

        assertThrows(IOException::class.java) {
            StorageBackupManager(context).discardRestoreStage("../outside")
        }
    }
}
