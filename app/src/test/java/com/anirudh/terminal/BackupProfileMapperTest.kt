package com.anirudh.terminal

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupProfileMapperTest {
    @Test
    fun collectsProfileIdsAcrossLearningNamespaces() {
        assertEquals(
            setOf("profile-a", "profile-b"),
            BackupProfileMapper.collectProfileIds(
                setOf(
                    "terminal_learning_profile-a",
                    "terminal_assessment_profile-a",
                    "terminal_achievements_profile-b",
                    "terminal_practice_profile-b",
                    "terminal_preferences"
                )
            )
        )
    }

    @Test
    fun mapsSingleProfileBackupToCurrentActiveProfile() {
        val mapping = BackupProfileMapper.createIdMapping(
            backupProfileIds = setOf("old-profile"),
            localProfileIds = setOf("current-profile", "other-profile"),
            activeProfileId = "current-profile"
        )
        assertEquals(mapOf("old-profile" to "current-profile"), mapping)
        assertEquals(
            "terminal_learning_current-profile",
            BackupProfileMapper.remapPreferenceName("terminal_learning_old-profile", mapping)
        )
    }

    @Test
    fun preservesMatchingProfileIdsInMultiProfileBackup() {
        val mapping = BackupProfileMapper.createIdMapping(
            backupProfileIds = setOf("profile-a", "profile-b"),
            localProfileIds = setOf("profile-a", "profile-b", "profile-c"),
            activeProfileId = "profile-c"
        )
        assertEquals(mapOf("profile-a" to "profile-a", "profile-b" to "profile-b"), mapping)
    }

    @Test
    fun rejectsUnmatchedMultiProfileBackup() {
        assertThrows(IOException::class.java) {
            BackupProfileMapper.createIdMapping(
                backupProfileIds = setOf("backup-a", "backup-b"),
                localProfileIds = setOf("local-a", "local-b"),
                activeProfileId = "local-a"
            )
        }
    }

    @Test
    fun leavesGlobalPreferenceNamesUnchanged() {
        assertEquals(
            "terminal_preferences",
            BackupProfileMapper.remapPreferenceName("terminal_preferences", emptyMap())
        )
        assertEquals(
            "terminal_learning",
            BackupProfileMapper.remapPreferenceName("terminal_learning", emptyMap())
        )
    }
}
