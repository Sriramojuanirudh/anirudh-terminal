package com.anirudh.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class WorkspaceTabWarmCacheTest {
    @Test fun terminalIsAlwaysRetained() {
        assertEquals(listOf(0, 1, 2), WorkspaceTabWarmCache.update(listOf(0, 1, 2), 0))
    }

    @Test fun keepsOnlyTwoMostRecentlyUsedNonTerminalTabs() {
        assertEquals(listOf(0, 2, 3), WorkspaceTabWarmCache.update(listOf(0, 1, 2), 3))
    }

    @Test fun selectingExistingTabMovesItToMostRecentPosition() {
        assertEquals(listOf(0, 3, 1), WorkspaceTabWarmCache.update(listOf(0, 1, 3), 1))
    }

    @Test fun removesDuplicatesAndInvalidCachedTabIds() {
        assertEquals(listOf(0, 2, 3), WorkspaceTabWarmCache.update(listOf(0, 99, 2, 2), 3))
    }

    @Test fun lowRamPolicyKeepsOnlyOneNonTerminalWorkspaceWarm() {
        assertEquals(listOf(0, 3), WorkspaceTabWarmCache.update(listOf(0, 1, 2), 3, 1))
    }

    @Test fun rejectsInvalidWarmCacheLimit() {
        assertThrows(IllegalArgumentException::class.java) {
            WorkspaceTabWarmCache.update(listOf(0), 1, 0)
        }
    }

    @Test fun rejectsUnknownSelectedTab() {
        assertThrows(IllegalArgumentException::class.java) {
            WorkspaceTabWarmCache.update(listOf(0), 6)
        }
    }
}
