package com.anirudh.terminal.enterprise

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class EnterpriseWorkflowRunStatus(val label: String) {
    WAITING_APPROVAL("Waiting for approval"), COMPLETED("Completed"), REJECTED("Rejected")
}

data class EnterpriseWorkflowDefinition(
    val id: String,
    val workspaceId: String,
    val moduleId: EnterpriseModuleId,
    val name: String,
    val targetStatus: EnterpriseRecordStatus,
    val requiresApproval: Boolean,
    val createdAtEpochMillis: Long
)

data class EnterpriseWorkflowRun(
    val id: String,
    val workspaceId: String,
    val workflowId: String,
    val workflowName: String,
    val recordId: String,
    val recordTitle: String,
    val moduleId: EnterpriseModuleId,
    val targetStatus: EnterpriseRecordStatus,
    val status: EnterpriseWorkflowRunStatus,
    val createdAtEpochMillis: Long,
    val decidedAtEpochMillis: Long? = null,
    val reviewerNote: String = ""
)

object EnterpriseWorkflowValidator {
    fun validate(name: String, workspaceId: String, moduleId: EnterpriseModuleId?,
                 enabledModules: Set<EnterpriseModuleId>, targetStatus: EnterpriseRecordStatus): String? {
        if (workspaceId.isBlank()) return "A valid workspace is required."
        if (name.trim().length !in 3..48) return "Workflow name must contain 3 to 48 characters."
        if (name.any(Char::isISOControl)) return "Workflow name contains unsupported characters."
        if (moduleId == null || moduleId !in enabledModules) return "Choose an enabled module."
        if (targetStatus == EnterpriseRecordStatus.OPEN) return "Choose In progress or Done as the target status."
        return null
    }
}

object EnterpriseWorkflowEngine {
    fun start(workflow: EnterpriseWorkflowDefinition, record: EnterpriseDemoRecord,
              nowEpochMillis: Long = System.currentTimeMillis()): EnterpriseWorkflowRun {
        require(workflow.workspaceId == record.workspaceId) { "Workflow and record must belong to the same workspace." }
        require(workflow.moduleId == record.moduleId) { "Workflow and record must belong to the same module." }
        require(EnterpriseRecordStatusTransition.isAllowed(record.status, workflow.targetStatus)) { "This workflow cannot apply the selected status transition to the current record." }
        return EnterpriseWorkflowRun(
            id = UUID.randomUUID().toString(), workspaceId = workflow.workspaceId,
            workflowId = workflow.id, workflowName = workflow.name, recordId = record.id,
            recordTitle = record.title, moduleId = record.moduleId,
            targetStatus = workflow.targetStatus,
            status = if (workflow.requiresApproval) EnterpriseWorkflowRunStatus.WAITING_APPROVAL
                     else EnterpriseWorkflowRunStatus.COMPLETED,
            createdAtEpochMillis = nowEpochMillis
        )
    }

    fun decide(run: EnterpriseWorkflowRun, approve: Boolean, note: String = "",
               nowEpochMillis: Long = System.currentTimeMillis()): EnterpriseWorkflowRun {
        require(run.status == EnterpriseWorkflowRunStatus.WAITING_APPROVAL) {
            "Only runs waiting for approval can be decided."
        }
        require(note.length <= 240 && note.none { it.isISOControl() && it != '\n' }) {
            "Reviewer note must be 240 characters or fewer and contain no unsupported control characters."
        }
        return run.copy(
            status = if (approve) EnterpriseWorkflowRunStatus.COMPLETED else EnterpriseWorkflowRunStatus.REJECTED,
            decidedAtEpochMillis = nowEpochMillis, reviewerNote = note.trim()
        )
    }
}

/** Device-local demo workflow store. Not a production authorization or audit system. */
class EnterpriseWorkflowStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "enterprise_studio_demo_workflows", Context.MODE_PRIVATE
    )
    private val mutex = Mutex()

    suspend fun listDefinitions(workspaceId: String): List<EnterpriseWorkflowDefinition> = mutex.withLock {
        withContext(Dispatchers.IO) { readDefinitions(workspaceId) }
    }

    suspend fun listRuns(workspaceId: String): List<EnterpriseWorkflowRun> = mutex.withLock {
        withContext(Dispatchers.IO) { readRuns(workspaceId).sortedByDescending { it.createdAtEpochMillis } }
    }

    suspend fun create(workspaceId: String, moduleId: EnterpriseModuleId, name: String,
                       targetStatus: EnterpriseRecordStatus, requiresApproval: Boolean): EnterpriseWorkflowDefinition =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                val current = readDefinitions(workspaceId)
                require(current.size < 30) { "This demo workspace supports up to 30 workflows." }
                require(current.none { it.name.equals(name.trim(), ignoreCase = true) }) {
                    "A workflow with this name already exists in this workspace."
                }
                val definition = EnterpriseWorkflowDefinition(
                    UUID.randomUUID().toString(), workspaceId, moduleId, name.trim(),
                    targetStatus, requiresApproval, System.currentTimeMillis()
                )
                writeDefinitions(workspaceId, current + definition)
                definition
            }
        }

    suspend fun addRun(run: EnterpriseWorkflowRun) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val current = readRuns(run.workspaceId)
            require(current.size < 200) { "This demo workspace supports up to 200 workflow runs." }
            writeRuns(run.workspaceId, current + run)
        }
    }

    suspend fun updateRun(run: EnterpriseWorkflowRun): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            val current = readRuns(run.workspaceId)
            val index = current.indexOfFirst { it.id == run.id }
            if (index < 0) return@withContext false
            writeRuns(run.workspaceId, current.toMutableList().apply { set(index, run) })
            true
        }
    }

    private fun readDefinitions(workspaceId: String): List<EnterpriseWorkflowDefinition> =
        readArray("definitions:$workspaceId") { item ->
            EnterpriseWorkflowDefinition(
                item.getString("id"), workspaceId,
                EnterpriseModuleId.valueOf(item.getString("module")),
                item.getString("name"),
                EnterpriseRecordStatus.valueOf(item.getString("target")),
                item.getBoolean("approval"), item.getLong("createdAt")
            )
        }

    private fun readRuns(workspaceId: String): List<EnterpriseWorkflowRun> =
        readArray("runs:$workspaceId") { item ->
            EnterpriseWorkflowRun(
                item.getString("id"), workspaceId, item.getString("workflowId"),
                item.getString("workflowName"), item.getString("recordId"),
                item.getString("recordTitle"), EnterpriseModuleId.valueOf(item.getString("module")),
                EnterpriseRecordStatus.valueOf(item.getString("target")),
                EnterpriseWorkflowRunStatus.valueOf(item.getString("status")),
                item.getLong("createdAt"),
                if (item.isNull("decidedAt")) null else item.getLong("decidedAt"),
                item.optString("note")
            )
        }

    private fun <T> readArray(key: String, decode: (JSONObject) -> T): List<T> {
        val raw = preferences.getString(key, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList { for (i in 0 until array.length()) add(decode(array.getJSONObject(i))) }
        } catch (error: Exception) {
            throw IllegalStateException("Could not read saved workflow data. Existing data was left untouched.", error)
        }
    }

    private fun writeDefinitions(workspaceId: String, values: List<EnterpriseWorkflowDefinition>) {
        val array = JSONArray()
        values.forEach { value ->
            array.put(JSONObject().put("id", value.id).put("module", value.moduleId.name)
                .put("name", value.name).put("target", value.targetStatus.name)
                .put("approval", value.requiresApproval).put("createdAt", value.createdAtEpochMillis))
        }
        persist("definitions:$workspaceId", array)
    }

    private fun writeRuns(workspaceId: String, values: List<EnterpriseWorkflowRun>) {
        val array = JSONArray()
        values.forEach { value ->
            array.put(JSONObject().put("id", value.id).put("workflowId", value.workflowId)
                .put("workflowName", value.workflowName).put("recordId", value.recordId)
                .put("recordTitle", value.recordTitle).put("module", value.moduleId.name)
                .put("target", value.targetStatus.name).put("status", value.status.name)
                .put("createdAt", value.createdAtEpochMillis)
                .put("decidedAt", value.decidedAtEpochMillis ?: JSONObject.NULL)
                .put("note", value.reviewerNote))
        }
        persist("runs:$workspaceId", array)
    }

    private fun persist(key: String, value: JSONArray) {
        check(preferences.edit().putString(key, value.toString()).commit()) {
            "Could not save workflow data on this device."
        }
    }
}

private const val MAX_VISIBLE_WORKFLOW_RECORDS = 20

private val WorkflowGold = Color(0xFFD8B56D)
private val WorkflowMuted = Color(0xFFA5ADBA)
private val WorkflowPanel = Color(0xFF151B26)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnterpriseWorkflowPanel(
    workspace: EnterpriseWorkspace,
    moduleStore: EnterpriseModuleConfigurationStore,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val workflowStore = remember(context) { EnterpriseWorkflowStore(context) }
    val recordStore = remember(context) { EnterpriseDemoRecordStore(context) }
    val scope = rememberCoroutineScope()
    var enabledModules by remember(workspace.id) { mutableStateOf(emptySet<EnterpriseModuleId>()) }
    var selectedModule by remember(workspace.id) { mutableStateOf<EnterpriseModuleId?>(null) }
    var records by remember(workspace.id) { mutableStateOf(emptyList<EnterpriseDemoRecord>()) }
    var definitions by remember(workspace.id) { mutableStateOf(emptyList<EnterpriseWorkflowDefinition>()) }
    var runs by remember(workspace.id) { mutableStateOf(emptyList<EnterpriseWorkflowRun>()) }
    var selectedRecordId by remember(workspace.id) { mutableStateOf<String?>(null) }
    var workflowName by remember(workspace.id) { mutableStateOf("") }
    var targetStatus by remember(workspace.id) { mutableStateOf(EnterpriseRecordStatus.IN_PROGRESS) }
    var requiresApproval by remember(workspace.id) { mutableStateOf(true) }
    var feedback by remember(workspace.id) { mutableStateOf<String?>(null) }
    var isLoading by remember(workspace.id) { mutableStateOf(true) }

    suspend fun refresh(module: EnterpriseModuleId?) {
        definitions = workflowStore.listDefinitions(workspace.id)
        runs = workflowStore.listRuns(workspace.id)
        if (module != null) {
            records = recordStore.list(workspace.id, module)
            selectedRecordId = records.firstOrNull()?.id
        }
    }

    LaunchedEffect(workspace.id) {
        try {
            enabledModules = moduleStore.load(workspace)
            selectedModule = enabledModules.sortedBy { it.ordinal }.firstOrNull()
            refresh(selectedModule)
        } catch (error: Exception) {
            feedback = error.message ?: "Could not load workflow data."
        } finally {
            isLoading = false
        }
    }

    Card(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = WorkflowPanel)) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("WORKFLOW BUILDER & APPROVALS • LOCAL DEMO", color = WorkflowGold,
                fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Text(workspace.name, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text("Create reviewed, fixed-action workflows for local demo records. No scripts, network actions or automatic external changes.",
                color = WorkflowMuted, style = MaterialTheme.typography.bodySmall)

            if (isLoading) {
                Text("Loading workflows...", color = WorkflowMuted)
            } else if (enabledModules.isEmpty()) {
                Text("Enable a business module before creating workflows.", color = WorkflowMuted)
            } else {
                Text("CREATE WORKFLOW", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                OutlinedTextField(value = workflowName, onValueChange = { workflowName = it.take(52) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Workflow name") }, placeholder = { Text("Example: Stock review") })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    enabledModules.sortedBy { it.ordinal }.forEach { module ->
                        FilterChip(selected = selectedModule == module, onClick = {
                            selectedModule = module
                            scope.launch { try { refresh(module) } catch (e: Exception) { feedback = e.message } }
                        }, label = { Text(EnterpriseModuleCatalog.all.first { it.id == module }.title, fontSize = 9.sp) })
                    }
                }
                Text("WHEN APPROVED, SET RECORD TO", color = WorkflowMuted, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(EnterpriseRecordStatus.IN_PROGRESS, EnterpriseRecordStatus.DONE).forEach { status ->
                        FilterChip(selected = targetStatus == status, onClick = { targetStatus = status },
                            label = { Text(status.label, fontSize = 10.sp) })
                    }
                }
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Require approval", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Keep the record unchanged until approved.", color = WorkflowMuted,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = requiresApproval, onCheckedChange = { requiresApproval = it })
                }
                Button(onClick = {
                    val validation = EnterpriseWorkflowValidator.validate(
                        workflowName, workspace.id, selectedModule, enabledModules, targetStatus
                    )
                    if (validation != null) feedback = validation
                    else scope.launch {
                        try {
                            workflowStore.create(workspace.id, selectedModule!!, workflowName,
                                targetStatus, requiresApproval)
                            workflowName = ""
                            refresh(selectedModule)
                            feedback = "Workflow saved on this device."
                        } catch (error: Exception) {
                            feedback = error.message ?: "Could not save workflow."
                        }
                    }
                }, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = WorkflowGold, contentColor = Color(0xFF17130B))) {
                    Text("SAVE WORKFLOW", fontWeight = FontWeight.Bold)
                }

                Text("RUN A WORKFLOW", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                if (records.isEmpty()) {
                    Text("Add a demo record in the Records panel for this module first.", color = WorkflowMuted,
                        style = MaterialTheme.typography.bodySmall)
                } else {
                    records.take(MAX_VISIBLE_WORKFLOW_RECORDS).forEach { record ->
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(record.title, color = Color.White, modifier = Modifier.weight(1f))
                            FilterChip(selected = selectedRecordId == record.id,
                                onClick = { selectedRecordId = record.id }, label = { Text("SELECT", fontSize = 9.sp) })
                        }
                    }
                    if (records.size > MAX_VISIBLE_WORKFLOW_RECORDS) {
                        Text(
                            "Showing the latest $MAX_VISIBLE_WORKFLOW_RECORDS of ${records.size} records.",
                            color = WorkflowMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    definitions.filter { it.moduleId == selectedModule }.forEach { definition ->
                        Surface(color = Color(0xFF202938), shape = RoundedCornerShape(9.dp)) {
                            Column(Modifier.fillMaxWidth().padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(definition.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("Target: ${definition.targetStatus.label} • ${if (definition.requiresApproval) "Approval required" else "No approval"}",
                                    color = WorkflowMuted, style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = {
                                    val record = records.firstOrNull { it.id == selectedRecordId }
                                    if (record == null) feedback = "Select a record first."
                                    else scope.launch {
                                        try {
                                            val run = EnterpriseWorkflowEngine.start(definition, record)
                                            workflowStore.addRun(run)
                                            if (run.status == EnterpriseWorkflowRunStatus.COMPLETED) {
                                                check(recordStore.updateStatus(workspace.id, record.id, run.targetStatus) != null) { "The linked record no longer exists." }
                                            }
                                            refresh(selectedModule)
                                            feedback = if (run.status == EnterpriseWorkflowRunStatus.WAITING_APPROVAL)
                                                "Run queued for approval. The record has not changed."
                                            else "Workflow completed and record status updated."
                                        } catch (error: Exception) {
                                            feedback = error.message ?: "Workflow could not run."
                                        }
                                    }
                                }) { Text("RUN ON SELECTED RECORD", color = WorkflowGold, fontSize = 10.sp) }
                            }
                        }
                    }
                }

                Text("APPROVAL QUEUE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                val pendingRuns = runs.filter { it.status == EnterpriseWorkflowRunStatus.WAITING_APPROVAL }
                if (pendingRuns.isEmpty()) Text("No pending approvals.", color = WorkflowMuted,
                    style = MaterialTheme.typography.bodySmall)
                pendingRuns.forEach { run ->
                    Surface(color = Color(0xFF202938), shape = RoundedCornerShape(9.dp)) {
                        Column(Modifier.fillMaxWidth().padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(run.workflowName, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("${run.recordTitle} → ${run.targetStatus.label}", color = WorkflowMuted,
                                style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    scope.launch {
                                        try {
                                            recordStore.updateStatus(workspace.id, run.recordId, run.targetStatus)
                                                ?: error("The linked record no longer exists.")
                                            val decided = EnterpriseWorkflowEngine.decide(run, true)
                                            check(workflowStore.updateRun(decided)) { "Approval history could not be saved." }
                                            refresh(selectedModule)
                                            feedback = "Approved. Record status updated."
                                        } catch (error: Exception) {
                                            feedback = error.message ?: "Could not approve this run."
                                        }
                                    }
                                }) { Text("APPROVE", color = WorkflowGold, fontSize = 10.sp) }
                                TextButton(onClick = {
                                    scope.launch {
                                        try {
                                            val decided = EnterpriseWorkflowEngine.decide(run, false)
                                            check(workflowStore.updateRun(decided)) { "Rejection history could not be saved." }
                                            refresh(selectedModule)
                                            feedback = "Workflow rejected. Record unchanged."
                                        } catch (error: Exception) {
                                            feedback = error.message ?: "Could not reject this run."
                                        }
                                    }
                                }) { Text("REJECT", color = Color(0xFFFFB4AB), fontSize = 10.sp) }
                            }
                        }
                    }
                }

                Text("RECENT RUN HISTORY • LATEST 12", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                runs.take(12).forEach { run ->
                    Text("${run.workflowName} • ${run.recordTitle} • ${run.status.label}",
                        color = WorkflowMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
            feedback?.let { Text(it, color = WorkflowGold, style = MaterialTheme.typography.bodySmall) }
            Text("Prototype only: one device, local demo preferences, no authenticated approver identity, no tamper-proof audit, no cloud synchronization or production authorization.",
                color = WorkflowMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}
