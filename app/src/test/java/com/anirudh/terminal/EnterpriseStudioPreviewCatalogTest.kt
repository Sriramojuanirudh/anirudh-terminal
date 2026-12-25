package com.anirudh.terminal

import com.anirudh.terminal.enterprise.EnterpriseStudioPreviewCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnterpriseStudioPreviewCatalogTest {
    @Test
    fun sampleWorkspacesHaveUniqueIds() {
        val workspaces = EnterpriseStudioPreviewCatalog.workspaces
        assertEquals(workspaces.size, workspaces.map { it.id }.distinct().size)
    }

    @Test
    fun everyPreviewWorkspaceIsExplicitlySampleData() {
        assertTrue(EnterpriseStudioPreviewCatalog.workspaces.isNotEmpty())
        assertTrue(EnterpriseStudioPreviewCatalog.workspaces.all { it.isSampleData })
    }

    @Test
    fun catalogIncludesMultipleIndustryExamples() {
        val industries = EnterpriseStudioPreviewCatalog.workspaces.map { it.industry }.distinct()
        assertTrue(industries.size >= 3)
    }
}
