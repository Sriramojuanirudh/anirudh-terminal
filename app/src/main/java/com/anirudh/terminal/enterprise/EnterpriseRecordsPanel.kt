package com.anirudh.terminal.enterprise

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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

enum class EnterpriseRecordStatus(val label: String) {
    OPEN("Open"), IN_PROGRESS("In progress"), DONE("Done")
}

/** Enforces forward-only record lifecycle transitions for every local workflow path. */
object EnterpriseRecordStatusTransition {
    fun isAllowed(current: EnterpriseRecordStatus, target: EnterpriseRecordStatus): Boolean =
        when (current) {
            EnterpriseRecordStatus.OPEN ->
                target == EnterpriseRecordStatus.IN_PROGRESS || target == EnterpriseRecordStatus.DONE
            EnterpriseRecordStatus.IN_PROGRESS -> target == EnterpriseRecordStatus.DONE
            EnterpriseRecordStatus.DONE -> false
        }
}

data class EnterpriseDemoRecord(
    val id: String,
    val workspaceId: String,
    val moduleId: EnterpriseModuleId,
    val title: String,
    val details: String,
    val status: EnterpriseRecordStatus,
    val createdAtEpochMillis: Long
)

object EnterpriseRecordValidator {
    fun validate(title: String, details: String): String? {
        if (title.trim().length !in 2..72) return "Record title must contain 2 to 72 characters."
        if (title.any(Char::isISOControl)) return "Record title contains unsupported characters."
        if (details.length > 500) return "Details must be 500 characters or fewer."
        if (details.any { it.isISOControl() && it != '\n' && it != '\r' && it != '\t' }) {
            return "Details contain unsupported control characters."
        }
        return null
    }
}

/** Local fictional-data prototype only. Not encrypted production tenant storage. */
class EnterpriseDemoRecordStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "enterprise_studio_demo_records", Context.MODE_PRIVATE
    )
    private val mutex = Mutex()

    suspend fun list(workspaceId: String, moduleId: EnterpriseModuleId): List<EnterpriseDemoRecord> =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                require(workspaceId.isNotBlank()) { "A valid workspace is required." }
                readUnsafe(workspaceId).filter { it.moduleId == moduleId }
                    .sortedByDescending { it.createdAtEpochMillis }
            }
        }

    suspend fun create(
        workspaceId: String,
        moduleId: EnterpriseModuleId,
        title: String,
        details: String,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): EnterpriseDemoRecord = mutex.withLock {
        withContext(Dispatchers.IO) {
            require(workspaceId.isNotBlank()) { "A valid workspace is required." }
            val validation = EnterpriseRecordValidator.validate(title, details)
            require(validation == null) { validation ?: "Invalid record." }
            val existing = readUnsafe(workspaceId)
            require(existing.size < MAX_RECORDS_PER_WORKSPACE) {
                "This demo workspace supports up to $MAX_RECORDS_PER_WORKSPACE records."
            }
            val record = EnterpriseDemoRecord(
                id = UUID.randomUUID().toString(), workspaceId = workspaceId,
                moduleId = moduleId, title = title.trim(), details = details.trim(),
                status = EnterpriseRecordStatus.OPEN, createdAtEpochMillis = nowEpochMillis
            )
            persistUnsafe(workspaceId, existing + record)
            record
        }
    }

    suspend fun updateStatus(
        workspaceId: String,
        recordId: String,
        status: EnterpriseRecordStatus
    ): EnterpriseDemoRecord? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val existing = readUnsafe(workspaceId)
            val index = existing.indexOfFirst { it.id == recordId }
            if (index < 0) return@withContext null
            val current = existing[index]
            require(EnterpriseRecordStatusTransition.isAllowed(current.status, status)) {
                "This record status transition is not allowed."
            }
            val updated = current.copy(status = status)
            persistUnsafe(workspaceId, existing.toMutableList().apply { set(index, updated) })
            updated
        }
    }

    suspend fun delete(workspaceId: String, recordId: String): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            val existing = readUnsafe(workspaceId)
            if (existing.none { it.id == recordId }) return@withContext false
            persistUnsafe(workspaceId, existing.filterNot { it.id == recordId })
            true
        }
    }

    private fun readUnsafe(workspaceId: String): List<EnterpriseDemoRecord> {
        val raw = preferences.getString(workspaceId, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val module = EnterpriseModuleId.entries.firstOrNull { it.name == item.getString("moduleId") }
                        ?: error("A saved record contains an unknown module.")
                    val status = EnterpriseRecordStatus.entries.firstOrNull { it.name == item.getString("status") }
                        ?: error("A saved record contains an unknown status.")
                    add(EnterpriseDemoRecord(
                        id = item.getString("id"), workspaceId = workspaceId, moduleId = module,
                        title = item.getString("title"), details = item.optString("details"),
                        status = status, createdAtEpochMillis = item.optLong("createdAt")
                    ))
                }
            }
        } catch (error: Exception) {
            throw IllegalStateException(
                "Could not read this workspace's demo records. Saved data was left untouched.", error
            )
        }
    }

    private fun persistUnsafe(workspaceId: String, records: List<EnterpriseDemoRecord>) {
        val array = JSONArray()
        records.forEach { record ->
            array.put(JSONObject()
                .put("id", record.id).put("moduleId", record.moduleId.name)
                .put("title", record.title).put("details", record.details)
                .put("status", record.status.name).put("createdAt", record.createdAtEpochMillis))
        }
        check(preferences.edit().putString(workspaceId, array.toString()).commit()) {
            "Could not save demo records on this device."
        }
    }

    private companion object {
        const val MAX_RECORDS_PER_WORKSPACE = 200
    }
}

private val RecordGold = Color(0xFFD8B56D)
private val RecordMuted = Color(0xFFA5ADBA)
private val RecordPanel = Color(0xFF151B26)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnterpriseRecordsPanel(
    workspace: EnterpriseWorkspace,
    moduleStore: EnterpriseModuleConfigurationStore,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val recordStore = remember(context) { EnterpriseDemoRecordStore(context) }
    val scope = rememberCoroutineScope()
    var enabledModules by remember(workspace.id) { mutableStateOf(emptySet<EnterpriseModuleId>()) }
    var selectedModule by remember(workspace.id) { mutableStateOf<EnterpriseModuleId?>(null) }
    var records by remember(workspace.id) { mutableStateOf(emptyList<EnterpriseDemoRecord>()) }
    var title by remember(workspace.id) { mutableStateOf("") }
    var details by remember(workspace.id) { mutableStateOf("") }
    var feedback by remember(workspace.id) { mutableStateOf<String?>(null) }
    var isLoading by remember(workspace.id) { mutableStateOf(true) }
    var isSaving by remember(workspace.id) { mutableStateOf(false) }
    var pendingDelete by remember(workspace.id) { mutableStateOf<EnterpriseDemoRecord?>(null) }

    fun refresh(module: EnterpriseModuleId) {
        scope.launch {
            isLoading = true
            try {
                records = recordStore.list(workspace.id, module)
                feedback = null
            } catch (error: Exception) {
                feedback = error.message ?: "Could not load demo records."
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(workspace.id, moduleStore) {
        isLoading = true
        try {
            enabledModules = moduleStore.load(workspace)
            selectedModule = enabledModules.sortedBy { it.ordinal }.firstOrNull()
            selectedModule?.let { records = recordStore.list(workspace.id, it) }
        } catch (error: Exception) {
            feedback = error.message ?: "Could not load enabled modules."
        } finally {
            isLoading = false
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = RecordPanel)
    ) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("BUSINESS RECORDS • LOCAL DEMO", color = RecordGold,
                fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Text(workspace.name, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text("Create sample records and track their status inside each enabled module.",
                color = RecordMuted, style = MaterialTheme.typography.bodySmall)

            if (enabledModules.isEmpty() && !isLoading) {
                Text("No modules are enabled. Open Configure Modules and enable at least one module first.",
                    color = RecordMuted, style = MaterialTheme.typography.bodySmall)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    enabledModules.sortedBy { it.ordinal }.forEach { module ->
                        FilterChip(
                            selected = selectedModule == module,
                            onClick = {
                                selectedModule = module
                                title = ""
                                details = ""
                                refresh(module)
                            },
                            label = { Text(EnterpriseModuleCatalog.all.first { it.id == module }.title, fontSize = 10.sp) }
                        )
                    }
                }
                selectedModule?.let { module ->
                    OutlinedTextField(
                        value = title, onValueChange = { title = it.take(80) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Record title") }, placeholder = { Text("Example: Product batch A-104") }
                    )
                    OutlinedTextField(
                        value = details, onValueChange = { details = it.take(500) },
                        modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4,
                        label = { Text("Details (optional)") }
                    )
                    Button(
                        onClick = {
                            val validation = EnterpriseRecordValidator.validate(title, details)
                            if (validation != null) feedback = validation
                            else scope.launch {
                                isSaving = true
                                try {
                                    recordStore.create(workspace.id, module, title, details)
                                    title = ""
                                    details = ""
                                    records = recordStore.list(workspace.id, module)
                                    feedback = "Demo record saved on this device."
                                } catch (error: Exception) {
                                    feedback = error.message ?: "Could not save this record."
                                } finally {
                                    isSaving = false
                                }
                            }
                        },
                        enabled = !isSaving,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = RecordGold, contentColor = Color(0xFF17130B))
                    ) { Text(if (isSaving) "SAVING..." else "ADD DEMO RECORD", fontWeight = FontWeight.Bold) }

                    Text("RECORDS (${records.size}/200)", color = Color.White,
                        fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    if (isLoading) Text("Loading records...", color = RecordMuted)
                    else if (records.isEmpty()) Text("No records in this module yet.", color = RecordMuted,
                        style = MaterialTheme.typography.bodySmall)
                    else records.take(20).forEach { record ->
                        Surface(color = Color(0xFF202938), shape = RoundedCornerShape(10.dp)) {
                            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(record.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                                if (record.details.isNotBlank()) Text(record.details, color = RecordMuted,
                                    style = MaterialTheme.typography.bodySmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    EnterpriseRecordStatus.entries.forEach { status ->
                                        FilterChip(
                                            selected = record.status == status,
                                            onClick = {
                                                scope.launch {
                                                    try {
                                                        recordStore.updateStatus(workspace.id, record.id, status)
                                                        records = recordStore.list(workspace.id, module)
                                                    } catch (error: Exception) {
                                                        feedback = error.message ?: "Could not update status."
                                                    }
                                                }
                                            },
                                            label = { Text(status.label, fontSize = 9.sp) }
                                        )
                                    }
                                    TextButton(onClick = { pendingDelete = record }) {
                                        Text("DELETE", color = Color(0xFFFFB4AB), fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    }
                    if (records.size > 20) Text("Showing the latest 20 of ${records.size} records.", color = RecordMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
            feedback?.let { Text(it, color = RecordGold, style = MaterialTheme.typography.bodySmall) }
            Text("Fictional sample data only. Records are stored locally on this device; this is not production company storage or multi-user access.",
                color = RecordMuted, style = MaterialTheme.typography.bodySmall)
        }
    }

    pendingDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete demo record?") },
            text = { Text("This removes '${record.title}' from this device.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    scope.launch {
                        try {
                            recordStore.delete(workspace.id, record.id)
                            selectedModule?.let { records = recordStore.list(workspace.id, it) }
                        } catch (error: Exception) {
                            feedback = error.message ?: "Could not delete record."
                        }
                    }
                }) { Text("DELETE", color = Color(0xFFB3261E)) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("CANCEL") } }
        )
    }
}
