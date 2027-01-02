package com.anirudh.terminal

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupRestoreTransactionTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private data class Fixture(
        val root: File,
        val stagingRoot: File,
        val stage: File,
        val targetRoot: File,
        val transactionRoot: File,
        val preferenceName: String
    )

    private fun fixture(): Fixture {
        val root = File(context.cacheDir, "restore-transaction-\${System.nanoTime()}")
        val stagingRoot = File(root, "staging")
        val stage = File(stagingRoot, "stage-1")
        val targetRoot = File(root, "targets")
        val transactionRoot = File(root, "transactions")
        assertTrue(stage.mkdirs())
        assertTrue(targetRoot.mkdirs())
        val preferenceName = "terminal_learning_restore_tx_test"
        context.getSharedPreferences(preferenceName, Context.MODE_PRIVATE).edit().clear().commit()
        return Fixture(root, stagingRoot, stage, targetRoot, transactionRoot, preferenceName)
    }

    private fun transaction(
        f: Fixture,
        afterApply: ((Int) -> Unit)? = null,
        beforeRollback: ((Int) -> Unit)? = null
    ) = BackupRestoreTransaction(
        context = context,
        allowedFileRoot = f.targetRoot,
        allowedStagingRoot = f.stagingRoot,
        transactionRoot = f.transactionRoot,
        afterApplyOperation = afterApply,
        beforeRollbackOperation = beforeRollback
    )

    @Test
    fun replacesFileAndSharedPreferencesTogether() {
        val f = fixture()
        val target = File(f.targetRoot, "projects/readme.txt")
        assertTrue(target.parentFile!!.mkdirs())
        target.writeText("old project")
        val stagedFile = File(f.stage, "readme.txt").apply { writeText("new project") }
        val stagedPreferences = File(f.stage, "\${f.preferenceName}.xml").apply {
            writeText("""<map><string name="new_key">new value</string></map>""")
        }
        val preferences = context.getSharedPreferences(f.preferenceName, Context.MODE_PRIVATE)
        preferences.edit().putString("old_key", "old value").commit()

        try {
            val result = transaction(f).apply(
                f.stage,
                listOf(RestoreFileReplacement(stagedFile, target)),
                listOf(RestorePreferenceReplacement(f.preferenceName, stagedPreferences))
            )
            assertEquals(1, result.filesChanged)
            assertEquals(1, result.preferencesChanged)
            assertEquals("new project", target.readText())
            assertFalse(preferences.contains("old_key"))
            assertEquals("new value", preferences.getString("new_key", null))
        } finally {
            preferences.edit().clear().commit()
            f.root.deleteRecursively()
        }
    }

    @Test
    fun appliesStagedXmlToRemappedProfilePreferenceName() {
        val f = fixture()
        val mappedPreferenceName = "terminal_learning_active_profile_test"
        val preferences = context.getSharedPreferences(mappedPreferenceName, Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
        val stagedXml = File(f.stage, "terminal_learning_backup_profile_test.xml").apply {
            writeText("""<map><set name="completed_lessons"><string>01</string><string>02</string></set></map>""")
        }
        try {
            transaction(f).apply(
                f.stage,
                emptyList(),
                listOf(RestorePreferenceReplacement(mappedPreferenceName, stagedXml))
            )
            assertEquals("01,02", preferences.getString("completed_lessons", null))
        } finally {
            preferences.edit().clear().commit()
            f.root.deleteRecursively()
        }
    }

    @Test
    fun deletesTargetWhenReplacementSourceIsNull() {
        val f = fixture()
        val target = File(f.targetRoot, "projects/remove.txt")
        assertTrue(target.parentFile!!.mkdirs())
        target.writeText("remove")
        try {
            transaction(f).apply(f.stage, listOf(RestoreFileReplacement(null, target)), emptyList())
            assertFalse(target.exists())
        } finally {
            f.root.deleteRecursively()
        }
    }

    @Test
    fun failureAfterPreferenceWriteRollsBackFilesAndPreferences() {
        val f = fixture()
        val target = File(f.targetRoot, "projects/readme.txt")
        assertTrue(target.parentFile!!.mkdirs())
        target.writeText("original file")
        val stagedFile = File(f.stage, "readme.txt").apply { writeText("replacement file") }
        val stagedPreferences = File(f.stage, "\${f.preferenceName}.xml").apply {
            writeText("""<map><string name="new_key">new value</string></map>""")
        }
        val preferences = context.getSharedPreferences(f.preferenceName, Context.MODE_PRIVATE)
        preferences.edit().putString("old_key", "old value").commit()

        try {
            val failing = transaction(f, afterApply = { step ->
                if (step == 2) throw IOException("injected test failure")
            })
            assertThrows(IOException::class.java) {
                failing.apply(
                    f.stage,
                    listOf(RestoreFileReplacement(stagedFile, target)),
                    listOf(RestorePreferenceReplacement(f.preferenceName, stagedPreferences))
                )
            }
            assertEquals("original file", target.readText())
            assertEquals("old value", preferences.getString("old_key", null))
            assertFalse(preferences.contains("new_key"))
        } finally {
            preferences.edit().clear().commit()
            f.root.deleteRecursively()
        }
    }

    @Test
    fun interruptedRollbackRestoresFilesAndPreferencesFromJournal() {
        val f = fixture()
        val target = File(f.targetRoot, "projects/readme.txt")
        assertTrue(target.parentFile!!.mkdirs())
        target.writeText("original file")
        val stagedFile = File(f.stage, "readme.txt").apply { writeText("replacement file") }
        val stagedPreferences = File(f.stage, "\${f.preferenceName}.xml").apply {
            writeText("""<map><string name="new_key">new value</string></map>""")
        }
        val preferences = context.getSharedPreferences(f.preferenceName, Context.MODE_PRIVATE)
        preferences.edit().putString("old_key", "old value").commit()

        try {
            val interrupted = transaction(
                f,
                afterApply = { step -> if (step == 2) throw IOException("simulate interruption after apply") },
                beforeRollback = { throw IOException("simulate interruption during rollback") }
            )
            assertThrows(IOException::class.java) {
                interrupted.apply(
                    f.stage,
                    listOf(RestoreFileReplacement(stagedFile, target)),
                    listOf(RestorePreferenceReplacement(f.preferenceName, stagedPreferences))
                )
            }
            assertEquals("replacement file", target.readText())
            assertEquals("new value", preferences.getString("new_key", null))

            transaction(f).recoverPending()

            assertEquals("original file", target.readText())
            assertEquals("old value", preferences.getString("old_key", null))
            assertFalse(preferences.contains("new_key"))
        } finally {
            preferences.edit().clear().commit()
            f.root.deleteRecursively()
        }
    }

    @Test
    fun rejectsOutsideTargetBeforeChangingAnything() {
        val f = fixture()
        val outside = File(f.root, "outside.txt").apply { writeText("untouched") }
        val stagedFile = File(f.stage, "new.txt").apply { writeText("new") }
        try {
            assertThrows(IOException::class.java) {
                transaction(f).apply(f.stage, listOf(RestoreFileReplacement(stagedFile, outside)), emptyList())
            }
            assertEquals("untouched", outside.readText())
        } finally {
            f.root.deleteRecursively()
        }
    }

    @Test
    fun rejectsUnlistedAppPrivateTargets() {
        val f = fixture()
        val target = File(f.targetRoot, "profile-vault.xml").apply { writeText("protected") }
        val stagedFile = File(f.stage, "vault.xml").apply { writeText("replacement") }
        try {
            assertThrows(IOException::class.java) {
                transaction(f).apply(f.stage, listOf(RestoreFileReplacement(stagedFile, target)), emptyList())
            }
            assertEquals("protected", target.readText())
        } finally {
            f.root.deleteRecursively()
        }
    }

    @Test
    fun rejectsOverlappingFileTargetsBeforeMutation() {
        val f = fixture()
        val projectsTarget = File(f.targetRoot, "projects")
        assertTrue(projectsTarget.mkdirs())
        val nestedTarget = File(projectsTarget, "readme.txt").apply { writeText("original") }
        val stagedDirectory = File(f.stage, "projects").apply { mkdirs() }
        File(stagedDirectory, "readme.txt").writeText("replacement")
        val stagedFile = File(f.stage, "nested.txt").apply { writeText("nested") }

        try {
            assertThrows(IOException::class.java) {
                transaction(f).apply(
                    f.stage,
                    listOf(
                        RestoreFileReplacement(stagedDirectory, projectsTarget),
                        RestoreFileReplacement(stagedFile, nestedTarget)
                    ),
                    emptyList()
                )
            }
            assertEquals("original", nestedTarget.readText())
        } finally {
            f.root.deleteRecursively()
        }
    }

    @Test
    fun invalidPreferenceXmlIsRejectedBeforeFileMutation() {
        val f = fixture()
        val target = File(f.targetRoot, "projects/readme.txt")
        assertTrue(target.parentFile!!.mkdirs())
        target.writeText("original")
        val stagedFile = File(f.stage, "readme.txt").apply { writeText("replacement") }
        val invalidPreferences = File(f.stage, "\${f.preferenceName}.xml").apply {
            writeText("""<map><unknown name="unsafe" /></map>""")
        }
        try {
            assertThrows(IOException::class.java) {
                transaction(f).apply(
                    f.stage,
                    listOf(RestoreFileReplacement(stagedFile, target)),
                    listOf(RestorePreferenceReplacement(f.preferenceName, invalidPreferences))
                )
            }
            assertEquals("original", target.readText())
        } finally {
            f.root.deleteRecursively()
        }
    }
}
