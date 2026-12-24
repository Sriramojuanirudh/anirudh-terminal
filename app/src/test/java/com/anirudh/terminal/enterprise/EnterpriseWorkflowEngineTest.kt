package com.anirudh.terminal.enterprise

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class EnterpriseWorkflowEngineTest {
    private val workspaceId = "workspace-demo"
    private val record = EnterpriseDemoRecord(
        id = "record-1", workspaceId = workspaceId, moduleId = EnterpriseModuleId.INVENTORY,
        title = "Batch A-104", details = "", status = EnterpriseRecordStatus.OPEN,
        createdAtEpochMillis = 100L
    )

    private fun workflow(requiresApproval: Boolean = true) = EnterpriseWorkflowDefinition(
        id = "workflow-1", workspaceId = workspaceId, moduleId = EnterpriseModuleId.INVENTORY,
        name = "Stock review", targetStatus = EnterpriseRecordStatus.DONE,
        requiresApproval = requiresApproval, createdAtEpochMillis = 100L
    )

    @Test fun approvalWorkflowWaitsBeforeCompleting() {
        val run = EnterpriseWorkflowEngine.start(workflow(), record, 200L)
        assertEquals(EnterpriseWorkflowRunStatus.WAITING_APPROVAL, run.status)
        assertEquals(EnterpriseRecordStatus.DONE, run.targetStatus)
    }

    @Test fun noApprovalWorkflowCompletesImmediately() {
        val run = EnterpriseWorkflowEngine.start(workflow(false), record, 200L)
        assertEquals(EnterpriseWorkflowRunStatus.COMPLETED, run.status)
    }

    @Test fun approvalDecisionCompletesRun() {
        val waiting = EnterpriseWorkflowEngine.start(workflow(), record, 200L)
        val decided = EnterpriseWorkflowEngine.decide(waiting, true, "Reviewed", 300L)
        assertEquals(EnterpriseWorkflowRunStatus.COMPLETED, decided.status)
        assertEquals(300L, decided.decidedAtEpochMillis)
    }

    @Test fun rejectionDoesNotCompleteRun() {
        val waiting = EnterpriseWorkflowEngine.start(workflow(), record, 200L)
        val decided = EnterpriseWorkflowEngine.decide(waiting, false, "Needs correction", 300L)
        assertEquals(EnterpriseWorkflowRunStatus.REJECTED, decided.status)
    }

    @Test fun cannotDecideRunTwice() {
        val waiting = EnterpriseWorkflowEngine.start(workflow(), record, 200L)
        val decided = EnterpriseWorkflowEngine.decide(waiting, true)
        assertThrows(IllegalArgumentException::class.java) {
            EnterpriseWorkflowEngine.decide(decided, false)
        }
    }

    @Test fun rejectsCrossWorkspaceExecution() {
        val otherRecord = record.copy(workspaceId = "another-workspace")
        assertThrows(IllegalArgumentException::class.java) {
            EnterpriseWorkflowEngine.start(workflow(), otherRecord)
        }
    }

    @Test fun rejectsBackwardOrRepeatedStatusTransitions() {
        assertFalse(EnterpriseRecordStatusTransition.isAllowed(EnterpriseRecordStatus.DONE, EnterpriseRecordStatus.OPEN))
        assertFalse(EnterpriseRecordStatusTransition.isAllowed(EnterpriseRecordStatus.IN_PROGRESS, EnterpriseRecordStatus.OPEN))
        assertFalse(EnterpriseRecordStatusTransition.isAllowed(EnterpriseRecordStatus.OPEN, EnterpriseRecordStatus.OPEN))
        assertTrue(EnterpriseRecordStatusTransition.isAllowed(EnterpriseRecordStatus.OPEN, EnterpriseRecordStatus.DONE))
        assertTrue(EnterpriseRecordStatusTransition.isAllowed(EnterpriseRecordStatus.IN_PROGRESS, EnterpriseRecordStatus.DONE))
    }

    @Test fun workflowCannotTargetAnInvalidTransition() {
        val completedRecord = record.copy(status = EnterpriseRecordStatus.DONE)
        assertThrows(IllegalArgumentException::class.java) {
            EnterpriseWorkflowEngine.start(workflow(false), completedRecord)
        }
    }

    @Test fun validatorRejectsUnavailableModule() {
        assertNotNull(EnterpriseWorkflowValidator.validate(
            "Stock review", workspaceId, EnterpriseModuleId.BILLING,
            setOf(EnterpriseModuleId.INVENTORY), EnterpriseRecordStatus.DONE
        ))
    }

    @Test fun validatorAcceptsValidDefinition() {
        assertNull(EnterpriseWorkflowValidator.validate(
            "Stock review", workspaceId, EnterpriseModuleId.INVENTORY,
            setOf(EnterpriseModuleId.INVENTORY), EnterpriseRecordStatus.DONE
        ))
    }
}
