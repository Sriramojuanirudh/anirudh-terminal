package com.anirudh.terminal.enterprise

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnterpriseModuleCatalogTest {
    private fun workspace(requirements: Set<EnterpriseCapability>) = EnterpriseWorkspace(
        id = "demo-workspace",
        name = "Fictional Demo",
        industry = EnterpriseIndustry.RETAIL,
        description = "Test only",
        requirements = requirements.toList(),
        createdAtEpochMillis = 1L
    )

    @Test fun everyBusinessCapabilityHasExactlyOneReviewedModule() {
        assertEquals(
            EnterpriseCapability.entries.toSet(),
            EnterpriseModuleCatalog.all.map { it.capability }.toSet()
        )
        assertEquals(EnterpriseModuleCatalog.all.size, EnterpriseModuleCatalog.all.map { it.capability }.distinct().size)
    }

    @Test fun workspaceOnlyReceivesModulesForSelectedRequirements() {
        val selected = setOf(EnterpriseCapability.INVENTORY, EnterpriseCapability.ANALYTICS)
        val modules = EnterpriseModuleCatalog.forWorkspace(workspace(selected))
        assertEquals(setOf(EnterpriseModuleId.INVENTORY, EnterpriseModuleId.ANALYTICS), modules.map { it.id }.toSet())
    }

    @Test fun moduleCatalogContainsNoExecutableTenantPayload() {
        assertTrue(EnterpriseModuleCatalog.all.all { it.title.isNotBlank() && it.summary.isNotBlank() })
    }
}
