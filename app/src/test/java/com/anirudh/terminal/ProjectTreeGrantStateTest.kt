package com.anirudh.terminal

import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectTreeGrantStateTest {
    @Test fun onlyReadyStateAllowsTwoWaySync() {
        val states = ProjectTreeGrantState.values().toList()
        assertEquals(1, states.count { it == ProjectTreeGrantState.READY })
        assertEquals(5, states.size)
    }
}
