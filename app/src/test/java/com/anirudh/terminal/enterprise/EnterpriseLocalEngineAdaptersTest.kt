package com.anirudh.terminal.enterprise

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EnterpriseLocalEngineAdaptersTest {
    private val workspace = "workspace-alpha"

    private fun record(
        id: String,
        status: EnterpriseRecordStatus = EnterpriseRecordStatus.OPEN,
        workspaceId: String = workspace,
        module: EnterpriseModuleId = EnterpriseModuleId.INVENTORY
    ) = EnterpriseDemoRecord(
        id = id, workspaceId = workspaceId, moduleId = module,
        title = "Record $id", details = "Sample", status = status,
        createdAtEpochMillis = 1L
    )

    @Test fun validatesRecordsWithoutChangingThem() {
        val records = listOf(record("1"), record("2", EnterpriseRecordStatus.DONE))
        val report = EnterpriseLocalEngineAdapters.validateRecords(workspace, records)
        assertEquals(2, report.checked)
        assertEquals(2, report.valid)
        assertEquals(0, report.invalid)
        assertEquals(EnterpriseRecordStatus.OPEN, records.first().status)
    }

    @Test fun rejectsRecordsFromAnotherWorkspace() {
        assertThrows(IllegalArgumentException::class.java) {
            EnterpriseLocalEngineAdapters.analyzeRecords(workspace, listOf(record("1", workspaceId = "other")))
        }
    }

    @Test fun analyticsAggregatesStatusesAndModules() {
        val records = listOf(
            record("1"),
            record("2", EnterpriseRecordStatus.IN_PROGRESS),
            record("3", EnterpriseRecordStatus.DONE, module = EnterpriseModuleId.BILLING)
        )
        val report = EnterpriseLocalEngineAdapters.analyzeRecords(workspace, records)
        assertEquals(3, report.total)
        assertEquals(1, report.open)
        assertEquals(1, report.inProgress)
        assertEquals(1, report.done)
        assertEquals(2, report.byModule[EnterpriseModuleId.INVENTORY])
        assertEquals(1, report.byModule[EnterpriseModuleId.BILLING])
    }

    @Test fun rejectsOversizedLocalBatch() {
        assertThrows(IllegalArgumentException::class.java) {
            EnterpriseLocalEngineAdapters.analyzeRecords(workspace, List(2_001) { record(it.toString()) })
        }
    }
}
