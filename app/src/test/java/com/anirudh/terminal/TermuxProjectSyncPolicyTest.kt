package com.anirudh.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TermuxProjectSyncPolicyTest {
    private fun file(path: String, hash: Char = 'a', size: Long = 10) =
        SyncFileSnapshot(path, hash.toString().repeat(64), size)

    @Test fun importsWhenOnlyTermuxCopyChanged() {
        val base = ProjectSyncManifest(listOf(file("src/Main.kt")))
        val local = base
        val remote = ProjectSyncManifest(listOf(file("src/Main.kt", 'b')))
        assertEquals(ProjectSyncAction.IMPORT_FROM_TERMUX,
            TermuxProjectSyncPolicy.plan(base, local, remote).single().action)
    }

    @Test fun exportsWhenOnlyAppCopyChanged() {
        val base = ProjectSyncManifest(listOf(file("src/Main.kt")))
        val local = ProjectSyncManifest(listOf(file("src/Main.kt", 'c')))
        assertEquals(ProjectSyncAction.EXPORT_TO_TERMUX,
            TermuxProjectSyncPolicy.plan(base, local, base).single().action)
    }

    @Test fun reportsConflictWhenBothSidesChangeDifferently() {
        val base = ProjectSyncManifest(listOf(file("src/Main.kt")))
        val local = ProjectSyncManifest(listOf(file("src/Main.kt", 'b')))
        val remote = ProjectSyncManifest(listOf(file("src/Main.kt", 'c')))
        assertEquals(ProjectSyncAction.CONFLICT,
            TermuxProjectSyncPolicy.plan(base, local, remote).single().action)
    }

    @Test fun doesNotTreatConcurrentSameContentAsConflict() {
        val base = ProjectSyncManifest(listOf(file("README.md")))
        val changed = ProjectSyncManifest(listOf(file("README.md", 'b')))
        assertEquals(emptyList<ProjectSyncDecision>(),
            TermuxProjectSyncPolicy.plan(base, changed, changed))
    }

    @Test fun deletionConflictingWithEditIsConflict() {
        val base = ProjectSyncManifest(listOf(file("src/Main.kt")))
        val remote = ProjectSyncManifest(listOf(file("src/Main.kt", 'b')))
        assertEquals(ProjectSyncAction.CONFLICT,
            TermuxProjectSyncPolicy.plan(base, ProjectSyncManifest(emptyList()), remote).single().action)
    }

    @Test fun propagatesLocalDeletionOnlyWhenTermuxStillMatchesBase() {
        val base = ProjectSyncManifest(listOf(file("src/Main.kt")))
        assertEquals(ProjectSyncAction.DELETE_TERMUX,
            TermuxProjectSyncPolicy.plan(base, ProjectSyncManifest(emptyList()), base).single().action)
    }

    @Test fun propagatesTermuxDeletionOnlyWhenLocalStillMatchesBase() {
        val base = ProjectSyncManifest(listOf(file("src/Main.kt")))
        assertEquals(ProjectSyncAction.DELETE_LOCAL,
            TermuxProjectSyncPolicy.plan(base, base, ProjectSyncManifest(emptyList())).single().action)
    }

    @Test fun rejectsTraversalAndDuplicatePaths() {
        assertThrows(IllegalArgumentException::class.java) {
            TermuxProjectSyncPolicy.validateManifest(ProjectSyncManifest(listOf(file("../escape"))))
        }
        assertThrows(IllegalArgumentException::class.java) {
            TermuxProjectSyncPolicy.validateManifest(ProjectSyncManifest(listOf(file("a"), file("a"))))
        }
    }
}
