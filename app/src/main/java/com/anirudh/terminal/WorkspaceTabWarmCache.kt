package com.anirudh.terminal

/**
 * Bounds the number of composed workspace trees retained for fast navigation.
 *
 * Terminal is always retained because it owns a native session. At most two
 * recently used non-terminal workspaces stay composed; SaveableStateHolder preserves
 * saveable UI state for tabs evicted from this warm cache.
 */
internal object WorkspaceTabWarmCache {
    private const val TERMINAL_TAB = 0
    private const val MAX_WARM_NON_TERMINAL_TABS = 2
    private const val TAB_COUNT = 6

    fun update(
        current: List<Int>,
        selectedTab: Int,
        maxWarmNonTerminalTabs: Int = MAX_WARM_NON_TERMINAL_TABS
    ): List<Int> {
        require(selectedTab in TERMINAL_TAB until TAB_COUNT) { "Unknown workspace tab." }
        require(maxWarmNonTerminalTabs in 1..MAX_WARM_NON_TERMINAL_TABS) {
            "Warm workspace limit must be between 1 and $MAX_WARM_NON_TERMINAL_TABS."
        }
        val recent = current
            .asSequence()
            .filter { it in 1 until TAB_COUNT && it != selectedTab }
            .distinct()
            .toList()
            .takeLast(maxWarmNonTerminalTabs)
        val next = if (selectedTab == TERMINAL_TAB) recent
            else (recent + selectedTab).takeLast(MAX_WARM_NON_TERMINAL_TABS)
        return listOf(TERMINAL_TAB) + next
    }
}
