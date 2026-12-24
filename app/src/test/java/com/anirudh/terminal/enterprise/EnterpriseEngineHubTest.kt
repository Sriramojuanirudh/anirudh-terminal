package com.anirudh.terminal.enterprise

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class EnterpriseEngineHubTest {
    private val workspaceId = "workspace-retail"

    @Test fun registryContainsEightSpecializedEngines() {
        assertEquals(8, EnterpriseEngineRegistry.all.size)
        assertEquals(8, EnterpriseEngineRegistry.all.map { it.type }.distinct().size)
    }

    @Test fun everyEngineHasAValidRecommendedModel() {
        EnterpriseEngineRegistry.all.forEach { definition ->
            assertTrue(definition.models.contains(definition.recommendedModel))
        }
    }

    @Test fun acceptsSupportedWorkflowModel() {
        val config = EnterpriseEngineConfiguration(
            workspaceId, EnterpriseEngineType.WORKFLOW, true,
            EnterpriseEngineModel.PARALLEL, EnterpriseEngineRunMode.REQUIRE_APPROVAL
        )
        assertNull(EnterpriseEngineConfigurationValidator.validate(workspaceId, config))
    }

    @Test fun rejectsModelNotSupportedByEngine() {
        val config = EnterpriseEngineConfiguration(
            workspaceId, EnterpriseEngineType.WORKFLOW, true,
            EnterpriseEngineModel.CLOUD_API, EnterpriseEngineRunMode.REQUIRE_APPROVAL
        )
        assertNotNull(EnterpriseEngineConfigurationValidator.validate(workspaceId, config))
    }

    @Test fun rejectsCrossWorkspaceConfiguration() {
        val config = EnterpriseEngineConfiguration(
            "other-workspace", EnterpriseEngineType.DATA, true,
            EnterpriseEngineModel.BATCH, EnterpriseEngineRunMode.REQUIRE_APPROVAL
        )
        assertNotNull(EnterpriseEngineConfigurationValidator.validate(workspaceId, config))
    }

    @Test fun governanceCannotUseManualExecution() {
        val config = EnterpriseEngineConfiguration(
            workspaceId, EnterpriseEngineType.GOVERNANCE, true,
            EnterpriseEngineModel.ROLE_BASED, EnterpriseEngineRunMode.MANUAL
        )
        assertNotNull(EnterpriseEngineConfigurationValidator.validate(workspaceId, config))
    }

    @Test fun disabledEngineCannotPreparePreview() {
        val config = EnterpriseEngineConfiguration(
            workspaceId, EnterpriseEngineType.ANALYTICS, false,
            EnterpriseEngineModel.RULE_BASED, EnterpriseEngineRunMode.PREVIEW_ONLY
        )
        assertThrows(IllegalArgumentException::class.java) {
            EnterpriseEngineRuntime.preparePreview(config)
        }
    }

    @Test fun previewDescribesPlanWithoutExecutingExternalWork() {
        val config = EnterpriseEngineConfiguration(
            workspaceId, EnterpriseEngineType.ANALYTICS, true,
            EnterpriseEngineModel.HISTORICAL, EnterpriseEngineRunMode.PREVIEW_ONLY
        )
        val preview = EnterpriseEngineRuntime.preparePreview(config)
        assertEquals("Analytics", preview.title)
        assertEquals("Historical", preview.model)
        assertTrue(preview.explanation.contains("No external action"))
    }

    @Test fun acceptsCustomizedDevelopmentProfile() {
        val config = EnterpriseEngineConfiguration(
            workspaceId, EnterpriseEngineType.AUTOMATION, true,
            EnterpriseEngineModel.TRIGGER_BASED, EnterpriseEngineRunMode.REQUIRE_APPROVAL,
            profileName = "Retail stock monitor", developmentNotes = "Review low stock before ordering.",
            maxRetries = 3, timeoutSeconds = 60
        )
        assertNull(EnterpriseEngineConfigurationValidator.validate(workspaceId, config))
        val preview = EnterpriseEngineRuntime.preparePreview(config)
        assertEquals("Retail stock monitor", preview.profileName)
        assertEquals(3, preview.maxRetries)
        assertEquals(60, preview.timeoutSeconds)
    }

    @Test fun rejectsOutOfRangeDevelopmentSettings() {
        val config = EnterpriseEngineConfiguration(
            workspaceId, EnterpriseEngineType.DATA, true,
            EnterpriseEngineModel.BATCH, EnterpriseEngineRunMode.REQUIRE_APPROVAL,
            maxRetries = 9, timeoutSeconds = 30
        )
        assertNotNull(EnterpriseEngineConfigurationValidator.validate(workspaceId, config))
    }

    @Test fun rejectsOversizedDevelopmentNotes() {
        val config = EnterpriseEngineConfiguration(
            workspaceId, EnterpriseEngineType.DATA, true,
            EnterpriseEngineModel.BATCH, EnterpriseEngineRunMode.REQUIRE_APPROVAL,
            developmentNotes = "x".repeat(161)
        )
        assertNotNull(EnterpriseEngineConfigurationValidator.validate(workspaceId, config))
    }

    @Test fun eachEngineDeclaresARestrictedPermissionScope() {
        EnterpriseEngineRegistry.all.forEach { definition ->
            assertFalse(definition.permissionScope.isBlank())
        }
    }
}
