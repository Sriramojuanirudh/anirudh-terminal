package com.anirudh.terminal.enterprise

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EnterpriseWorkspaceValidatorTest {
    @Test fun acceptsValidFictionalWorkspaceDraft() {
        val draft = EnterpriseWorkspaceDraft("Northstar Demo", EnterpriseIndustry.RETAIL,
            "Fictional retail workspace", setOf(EnterpriseCapability.INVENTORY))
        assertNull(EnterpriseWorkspaceValidator.validate(draft))
    }
    @Test fun rejectsBlankOrTooShortName() {
        val draft = EnterpriseWorkspaceDraft(" ", EnterpriseIndustry.OTHER, "", setOf(EnterpriseCapability.TEAM))
        assertEquals("Company name must contain 2 to 48 characters.", EnterpriseWorkspaceValidator.validate(draft))
    }
    @Test fun requiresAtLeastOneBusinessRequirement() {
        val draft = EnterpriseWorkspaceDraft("Demo Co", EnterpriseIndustry.TECHNOLOGY, "", emptySet())
        assertEquals("Choose at least one business requirement.", EnterpriseWorkspaceValidator.validate(draft))
    }
    @Test fun rejectsOverlongDescription() {
        val draft = EnterpriseWorkspaceDraft("Demo Co", EnterpriseIndustry.SERVICES, "x".repeat(241),
            setOf(EnterpriseCapability.PROJECTS))
        assertEquals("Description must be 240 characters or fewer.", EnterpriseWorkspaceValidator.validate(draft))
    }
}
