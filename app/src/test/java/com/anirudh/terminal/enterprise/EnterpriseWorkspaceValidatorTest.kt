package com.anirudh.terminal.enterprise

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EnterpriseWorkspaceValidatorTest {
    private fun validDraft(
        name: String = "Northstar Demo",
        description: String = "Fictional retail workspace",
        requirements: Set<EnterpriseCapability> = setOf(EnterpriseCapability.INVENTORY)
    ) = EnterpriseWorkspaceDraft(name, EnterpriseIndustry.RETAIL, description, requirements)

    @Test fun acceptsValidFictionalWorkspaceDraft() {
        assertNull(EnterpriseWorkspaceValidator.validate(validDraft()))
    }
    @Test fun trimsWhitespaceBeforeCheckingNameLength() {
        assertNull(EnterpriseWorkspaceValidator.validate(validDraft(name = "  Demo Co  ")))
    }
    @Test fun rejectsBlankOrTooShortName() {
        assertEquals("Company name must contain 2 to 48 characters.",
            EnterpriseWorkspaceValidator.validate(validDraft(name = " ")))
    }
    @Test fun rejectsOverlongName() {
        assertEquals("Company name must contain 2 to 48 characters.",
            EnterpriseWorkspaceValidator.validate(validDraft(name = "x".repeat(49))))
    }
    @Test fun rejectsControlCharactersInName() {
        assertEquals("Company name contains unsupported characters.",
            EnterpriseWorkspaceValidator.validate(validDraft(name = "Demo\\nCo")))
    }
    @Test fun requiresAtLeastOneBusinessRequirement() {
        assertEquals("Choose at least one business requirement.",
            EnterpriseWorkspaceValidator.validate(validDraft(requirements = emptySet())))
    }
    @Test fun rejectsOverlongDescriptionAfterTrimming() {
        assertEquals("Description must be 240 characters or fewer.",
            EnterpriseWorkspaceValidator.validate(validDraft(description = "x".repeat(241))))
    }
}
