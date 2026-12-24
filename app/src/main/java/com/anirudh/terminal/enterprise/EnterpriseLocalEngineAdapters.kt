package com.anirudh.terminal.enterprise

/**
 * Deterministic, local-only adapters for the first executable Enterprise engines.
 * They accept only typed app data and never interpret scripts, expressions or tenant code.
 */
data class EnterpriseDataValidationReport(
    val checked: Int,
    val valid: Int,
    val invalid: Int
)

data class EnterpriseAnalyticsReport(
    val total: Int,
    val open: Int,
    val inProgress: Int,
    val done: Int,
    val byModule: Map<EnterpriseModuleId, Int>
)

data class EnterpriseLocalExecutionResult(
    val workspaceId: String,
    val recordId: String,
    val previousStatus: EnterpriseRecordStatus,
    val newStatus: EnterpriseRecordStatus,
    val executedAtEpochMillis: Long
)

object EnterpriseLocalEngineAdapters {
    fun validateRecords(
        workspaceId: String,
        records: List<EnterpriseDemoRecord>
    ): EnterpriseDataValidationReport {
        require(workspaceId.isNotBlank()) { "A valid workspace is required." }
        require(records.size <= 2_000) { "Local validation is limited to 2,000 records per run." }
        require(records.all { it.workspaceId == workspaceId }) {
            "Records from another workspace cannot be processed."
        }
        val valid = records.count {
            EnterpriseRecordValidator.validate(it.title, it.details) == null
        }
        return EnterpriseDataValidationReport(
            checked = records.size,
            valid = valid,
            invalid = records.size - valid
        )
    }

    fun analyzeRecords(
        workspaceId: String,
        records: List<EnterpriseDemoRecord>
    ): EnterpriseAnalyticsReport {
        require(workspaceId.isNotBlank()) { "A valid workspace is required." }
        require(records.size <= 2_000) { "Local analytics is limited to 2,000 records per run." }
        require(records.all { it.workspaceId == workspaceId }) {
            "Records from another workspace cannot be analyzed."
        }
        return EnterpriseAnalyticsReport(
            total = records.size,
            open = records.count { it.status == EnterpriseRecordStatus.OPEN },
            inProgress = records.count { it.status == EnterpriseRecordStatus.IN_PROGRESS },
            done = records.count { it.status == EnterpriseRecordStatus.DONE },
            byModule = records.groupingBy { it.moduleId }.eachCount()
        )
    }

    suspend fun executeApprovedStatusChange(
        configuration: EnterpriseEngineConfiguration,
        recordStore: EnterpriseDemoRecordStore,
        recordId: String,
        targetStatus: EnterpriseRecordStatus,
        approvalGranted: Boolean,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): EnterpriseLocalExecutionResult {
        val error = EnterpriseEngineConfigurationValidator.validate(
            configuration.workspaceId, configuration
        )
        require(error == null) { error ?: "Invalid engine configuration." }
        require(configuration.enabled) { "Enable the workflow engine before execution." }
        require(configuration.type == EnterpriseEngineType.WORKFLOW) {
            "Only the workflow engine can change business-record status."
        }
        require(targetStatus != EnterpriseRecordStatus.OPEN) {
            "A workflow cannot move a record back to Open."
        }
        if (configuration.runMode == EnterpriseEngineRunMode.REQUIRE_APPROVAL) {
            require(approvalGranted) { "This workflow requires explicit approval before execution." }
        }

        var record: EnterpriseDemoRecord? = null
        for (module in EnterpriseModuleId.entries) {
            record = recordStore.list(configuration.workspaceId, module)
                .firstOrNull { it.id == recordId }
            if (record != null) break
        }
        val selectedRecord = record
            ?: throw IllegalArgumentException("The record does not exist in this workspace.")

        val allowed = when (selectedRecord.status) {
            EnterpriseRecordStatus.OPEN -> targetStatus == EnterpriseRecordStatus.IN_PROGRESS ||
                targetStatus == EnterpriseRecordStatus.DONE
            EnterpriseRecordStatus.IN_PROGRESS -> targetStatus == EnterpriseRecordStatus.DONE
            EnterpriseRecordStatus.DONE -> false
        }
        require(allowed) { "This status transition is not allowed." }

        val updated = recordStore.updateStatus(configuration.workspaceId, selectedRecord.id, targetStatus)
            ?: throw IllegalStateException("The record changed before the workflow could finish.")
        return EnterpriseLocalExecutionResult(
            workspaceId = configuration.workspaceId,
            recordId = updated.id,
            previousStatus = selectedRecord.status,
            newStatus = updated.status,
            executedAtEpochMillis = nowEpochMillis
        )
    }
}
