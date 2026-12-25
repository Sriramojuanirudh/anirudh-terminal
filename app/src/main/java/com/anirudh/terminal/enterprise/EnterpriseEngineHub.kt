package com.anirudh.terminal.enterprise

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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

enum class EnterpriseEngineType(val title: String, val summary: String) {
    WORKFLOW("Workflow Execution", "Runs reviewed business steps, conditions and approvals."),
    DATA("Data Processing", "Validates, transforms and organizes business records."),
    ANALYTICS("Analytics", "Builds summaries, trends and metric calculations."),
    AI("AI Intelligence", "Provides a controlled interface for optional AI providers."),
    INTEGRATION("Integration", "Connects approved APIs, webhooks and synchronization jobs."),
    AUTOMATION("Automation", "Schedules and coordinates repetitive business operations."),
    APPLICATION("Application Generation", "Composes forms, dashboards and schema-driven modules."),
    GOVERNANCE("Security & Governance", "Applies access policies, validation and audit requirements.")
}

enum class EnterpriseEngineModel(val label: String, val description: String) {
    SEQUENTIAL("Sequential", "Execute steps in a defined order."),
    PARALLEL("Parallel", "Run independent steps concurrently."),
    CONDITIONAL("Conditional", "Choose a path using validated rules."),
    EVENT_DRIVEN("Event-driven", "React to approved business events."),
    BATCH("Batch", "Process a bounded collection together."),
    STREAMING("Streaming", "Process incoming events continuously."),
    TRANSACTIONAL("Transactional", "Validate a change as one logical operation."),
    SCHEDULED("Scheduled", "Process data on a defined schedule."),
    RULE_BASED("Rule-based", "Use deterministic rules without an AI model."),
    HISTORICAL("Historical", "Analyze stored time-series records."),
    REAL_TIME("Real-time", "Calculate metrics as events arrive."),
    PREDICTIVE("Predictive", "Prepare a prediction workflow for a configured model."),
    CLOUD_API("Cloud AI API", "Connect to a separately configured provider."),
    LOCAL_MODEL("Local model", "Use a compatible model hosted on an approved device or server."),
    HYBRID("Hybrid", "Combine local rules and an approved model provider."),
    REST_API("REST API", "Connect through an explicitly configured HTTP API."),
    WEBHOOK("Webhook", "Receive or send approved event notifications."),
    SCHEDULED_SYNC("Scheduled sync", "Synchronize data on a controlled schedule."),
    TRIGGER_BASED("Trigger-based", "Start from an approved event or condition."),
    QUEUE_BASED("Queue-based", "Process bounded jobs through a queue."),
    HUMAN_IN_LOOP("Human review", "Require a person to review a proposed action."),
    TEMPLATE_BASED("Template-based", "Build from reviewed templates."),
    COMPONENT_BASED("Component-based", "Compose interfaces from approved components."),
    SCHEMA_DRIVEN("Schema-driven", "Generate forms from validated data schemas."),
    ROLE_BASED("Role-based access", "Grant capabilities according to assigned roles."),
    ATTRIBUTE_BASED("Attribute-based access", "Evaluate access using trusted attributes."),
    POLICY_BASED("Policy-based access", "Apply explicit allow/deny policies.")
}

enum class EnterpriseEngineRunMode(val label: String) {
    PREVIEW_ONLY("Preview only"),
    REQUIRE_APPROVAL("Require approval"),
    MANUAL("Manual execution")
}

data class EnterpriseEngineDefinition(
    val type: EnterpriseEngineType,
    val models: List<EnterpriseEngineModel>,
    val recommendedModel: EnterpriseEngineModel,
    val defaultMode: EnterpriseEngineRunMode,
    val permissionScope: String
)

object EnterpriseEngineRegistry {
    val all: List<EnterpriseEngineDefinition> = listOf(
        EnterpriseEngineDefinition(EnterpriseEngineType.WORKFLOW,
            listOf(EnterpriseEngineModel.SEQUENTIAL, EnterpriseEngineModel.PARALLEL, EnterpriseEngineModel.CONDITIONAL, EnterpriseEngineModel.EVENT_DRIVEN),
            EnterpriseEngineModel.CONDITIONAL, EnterpriseEngineRunMode.REQUIRE_APPROVAL, "Workspace records and workflow state"),
        EnterpriseEngineDefinition(EnterpriseEngineType.DATA,
            listOf(EnterpriseEngineModel.BATCH, EnterpriseEngineModel.STREAMING, EnterpriseEngineModel.TRANSACTIONAL, EnterpriseEngineModel.SCHEDULED),
            EnterpriseEngineModel.TRANSACTIONAL, EnterpriseEngineRunMode.REQUIRE_APPROVAL, "Selected workspace data"),
        EnterpriseEngineDefinition(EnterpriseEngineType.ANALYTICS,
            listOf(EnterpriseEngineModel.RULE_BASED, EnterpriseEngineModel.HISTORICAL, EnterpriseEngineModel.REAL_TIME, EnterpriseEngineModel.PREDICTIVE),
            EnterpriseEngineModel.RULE_BASED, EnterpriseEngineRunMode.PREVIEW_ONLY, "Aggregated workspace metrics"),
        EnterpriseEngineDefinition(EnterpriseEngineType.AI,
            listOf(EnterpriseEngineModel.RULE_BASED, EnterpriseEngineModel.CLOUD_API, EnterpriseEngineModel.LOCAL_MODEL, EnterpriseEngineModel.HYBRID),
            EnterpriseEngineModel.RULE_BASED, EnterpriseEngineRunMode.REQUIRE_APPROVAL, "Only explicitly authorized prompts and data"),
        EnterpriseEngineDefinition(EnterpriseEngineType.INTEGRATION,
            listOf(EnterpriseEngineModel.REST_API, EnterpriseEngineModel.WEBHOOK, EnterpriseEngineModel.SCHEDULED_SYNC, EnterpriseEngineModel.EVENT_DRIVEN),
            EnterpriseEngineModel.REST_API, EnterpriseEngineRunMode.REQUIRE_APPROVAL, "Allowlisted connector endpoints"),
        EnterpriseEngineDefinition(EnterpriseEngineType.AUTOMATION,
            listOf(EnterpriseEngineModel.TRIGGER_BASED, EnterpriseEngineModel.SCHEDULED, EnterpriseEngineModel.QUEUE_BASED, EnterpriseEngineModel.HUMAN_IN_LOOP),
            EnterpriseEngineModel.HUMAN_IN_LOOP, EnterpriseEngineRunMode.REQUIRE_APPROVAL, "Reviewed automation actions"),
        EnterpriseEngineDefinition(EnterpriseEngineType.APPLICATION,
            listOf(EnterpriseEngineModel.TEMPLATE_BASED, EnterpriseEngineModel.COMPONENT_BASED, EnterpriseEngineModel.SCHEMA_DRIVEN),
            EnterpriseEngineModel.SCHEMA_DRIVEN, EnterpriseEngineRunMode.MANUAL, "Approved UI components and schemas"),
        EnterpriseEngineDefinition(EnterpriseEngineType.GOVERNANCE,
            listOf(EnterpriseEngineModel.ROLE_BASED, EnterpriseEngineModel.ATTRIBUTE_BASED, EnterpriseEngineModel.POLICY_BASED),
            EnterpriseEngineModel.ROLE_BASED, EnterpriseEngineRunMode.REQUIRE_APPROVAL, "Workspace policy definitions")
    )

    fun definition(type: EnterpriseEngineType): EnterpriseEngineDefinition =
        all.first { it.type == type }
}

data class EnterpriseEngineConfiguration(
    val workspaceId: String,
    val type: EnterpriseEngineType,
    val enabled: Boolean,
    val model: EnterpriseEngineModel,
    val runMode: EnterpriseEngineRunMode,
    val profileName: String = type.title,
    val developmentNotes: String = "",
    val maxRetries: Int = 1,
    val timeoutSeconds: Int = 30,
    val version: Int = 2,
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
)

object EnterpriseEngineConfigurationValidator {
    fun validate(workspaceId: String, configuration: EnterpriseEngineConfiguration): String? {
        if (workspaceId.isBlank() || configuration.workspaceId != workspaceId) {
            return "Engine configuration belongs to a different workspace."
        }
        val definition = EnterpriseEngineRegistry.definition(configuration.type)
        if (configuration.model !in definition.models) return "This model is not supported by the selected engine."
        if (configuration.version !in 1..2) return "Unsupported engine configuration version."
        if (configuration.profileName.trim().length !in 3..40) return "Profile name must contain 3 to 40 characters."
        if (configuration.profileName.any(Char::isISOControl)) return "Profile name contains unsupported characters."
        if (configuration.developmentNotes.length > 160 ||
            configuration.developmentNotes.any { it.isISOControl() && it != '\n' && it != '\r' && it != '\t' }) {
            return "Development notes must be 160 characters or fewer."
        }
        if (configuration.maxRetries !in 0..5) return "Retry count must be between 0 and 5."
        if (configuration.timeoutSeconds !in 5..300) return "Execution timeout must be between 5 and 300 seconds."
        if (configuration.enabled && configuration.type == EnterpriseEngineType.GOVERNANCE &&
            configuration.runMode == EnterpriseEngineRunMode.MANUAL) {
            return "Governance policies cannot use unrestricted manual execution."
        }
        return null
    }
}

/** Local demo configuration only. It does not load models, connect providers or execute tenant code. */
class EnterpriseEngineConfigurationStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "enterprise_studio_engine_hub", Context.MODE_PRIVATE
    )
    private val mutex = Mutex()

    suspend fun list(workspaceId: String): List<EnterpriseEngineConfiguration> = mutex.withLock {
        withContext(Dispatchers.IO) { read(workspaceId).sortedBy { it.type.ordinal } }
    }

    suspend fun save(configuration: EnterpriseEngineConfiguration): EnterpriseEngineConfiguration = mutex.withLock {
        withContext(Dispatchers.IO) {
            val error = EnterpriseEngineConfigurationValidator.validate(configuration.workspaceId, configuration)
            require(error == null) { error ?: "Invalid engine configuration." }
            val current = read(configuration.workspaceId).toMutableList()
            val index = current.indexOfFirst { it.type == configuration.type }
            if (index >= 0) current[index] = configuration else current.add(configuration)
            check(current.size <= EnterpriseEngineRegistry.all.size) { "Engine configuration limit reached." }
            val array = JSONArray()
            current.forEach { item ->
                array.put(JSONObject().put("type", item.type.name).put("enabled", item.enabled)
                    .put("model", item.model.name).put("mode", item.runMode.name)
                    .put("profileName", item.profileName).put("developmentNotes", item.developmentNotes)
                    .put("maxRetries", item.maxRetries).put("timeoutSeconds", item.timeoutSeconds)
                    .put("version", 2).put("updatedAt", item.updatedAtEpochMillis))
            }
            check(preferences.edit().putString(configuration.workspaceId, array.toString()).commit()) {
                "Could not save engine configuration on this device."
            }
            configuration
        }
    }

    private fun read(workspaceId: String): List<EnterpriseEngineConfiguration> {
        val raw = preferences.getString(workspaceId, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val config = EnterpriseEngineConfiguration(
                        workspaceId = workspaceId,
                        type = EnterpriseEngineType.valueOf(item.getString("type")),
                        enabled = item.getBoolean("enabled"),
                        model = EnterpriseEngineModel.valueOf(item.getString("model")),
                        runMode = EnterpriseEngineRunMode.valueOf(item.getString("mode")),
                        profileName = item.optString("profileName", EnterpriseEngineType.valueOf(item.getString("type")).title),
                        developmentNotes = item.optString("developmentNotes"),
                        maxRetries = item.optInt("maxRetries", 1),
                        timeoutSeconds = item.optInt("timeoutSeconds", 30),
                        version = item.optInt("version", 1),
                        updatedAtEpochMillis = item.optLong("updatedAt")
                    )
                    val error = EnterpriseEngineConfigurationValidator.validate(workspaceId, config)
                    check(error == null) { error ?: "Invalid saved engine configuration." }
                    add(config)
                }
            }
        } catch (error: Exception) {
            throw IllegalStateException("Could not read engine settings. Saved data was left untouched.", error)
        }
    }
}

data class EnterpriseEnginePreview(
    val title: String,
    val model: String,
    val runMode: String,
    val permissionScope: String,
    val explanation: String,
    val profileName: String,
    val maxRetries: Int,
    val timeoutSeconds: Int
)

/** Safe preview planner: returns a plan only; it has no side effects and cannot run arbitrary code. */
object EnterpriseEngineRuntime {
    fun preparePreview(configuration: EnterpriseEngineConfiguration): EnterpriseEnginePreview {
        val error = EnterpriseEngineConfigurationValidator.validate(configuration.workspaceId, configuration)
        require(error == null) { error ?: "Invalid engine configuration." }
        require(configuration.enabled) { "Enable this engine before preparing a preview." }
        val definition = EnterpriseEngineRegistry.definition(configuration.type)
        val model = configuration.model
        return EnterpriseEnginePreview(
            title = configuration.type.title,
            model = model.label,
            runMode = configuration.runMode.label,
            permissionScope = definition.permissionScope,
            explanation = "Prepared a local preview plan using ${model.description.lowercase()}. No external action or company data was executed.",
            profileName = configuration.profileName,
            maxRetries = configuration.maxRetries,
            timeoutSeconds = configuration.timeoutSeconds
        )
    }
}

private val EngineGold = Color(0xFFD8B56D)
private val EngineMuted = Color(0xFFA5ADBA)
private val EnginePanel = Color(0xFF151B26)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnterpriseEngineHubPanel(workspace: EnterpriseWorkspace, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember(context) { EnterpriseEngineConfigurationStore(context) }
    val scope = rememberCoroutineScope()
    var configurations by remember(workspace.id) { mutableStateOf(emptyList<EnterpriseEngineConfiguration>()) }
    var loading by remember(workspace.id) { mutableStateOf(true) }
    var feedback by remember(workspace.id) { mutableStateOf<String?>(null) }
    var preview by remember(workspace.id) { mutableStateOf<EnterpriseEnginePreview?>(null) }
    var executionReport by remember(workspace.id) { mutableStateOf<String?>(null) }
    var profileNames by remember(workspace.id) { mutableStateOf(emptyMap<EnterpriseEngineType, String>()) }
    var developmentNotes by remember(workspace.id) { mutableStateOf(emptyMap<EnterpriseEngineType, String>()) }
    var retrySettings by remember(workspace.id) { mutableStateOf(emptyMap<EnterpriseEngineType, Int>()) }
    var timeoutSettings by remember(workspace.id) { mutableStateOf(emptyMap<EnterpriseEngineType, Int>()) }

    LaunchedEffect(workspace.id) {
        try {
            configurations = store.list(workspace.id)
        } catch (error: Exception) {
            feedback = error.message ?: "Could not load engine settings."
        } finally {
            loading = false
        }
    }

    fun configFor(definition: EnterpriseEngineDefinition): EnterpriseEngineConfiguration =
        configurations.firstOrNull { it.type == definition.type } ?: EnterpriseEngineConfiguration(
            workspaceId = workspace.id, type = definition.type, enabled = false,
            model = definition.recommendedModel, runMode = definition.defaultMode
        )

    Card(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = EnginePanel)) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("ANIRUDH ENGINE HUB", color = EngineGold, fontSize = 11.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(workspace.name, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text("Select an engine, change its execution model and save a workspace-specific configuration.",
                color = EngineMuted, style = MaterialTheme.typography.bodySmall)
            Surface(color = Color(0xFF302719), shape = RoundedCornerShape(9.dp)) {
                Text("MODEL CATALOGUE NOTE • These are execution strategies and provider modes, not downloadable AI weights. Provider connections and production execution are not enabled in this prototype.",
                    Modifier.padding(10.dp), color = Color(0xFFE7DCC8), style = MaterialTheme.typography.bodySmall)
            }
            if (loading) Text("Loading engine catalogue...", color = EngineMuted)
            else {
                Text("${configurations.count { it.enabled }} OF ${EnterpriseEngineRegistry.all.size} ENGINES ENABLED",
                    color = EngineGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                EnterpriseEngineRegistry.all.forEach { definition ->
                    val config = configFor(definition)
                    Surface(color = Color(0xFF202938), shape = RoundedCornerShape(10.dp)) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(definition.type.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text(definition.type.summary, color = EngineMuted, style = MaterialTheme.typography.bodySmall)
                                }
                                Switch(checked = config.enabled, onCheckedChange = { enabled ->
                                    val updated = config.copy(enabled = enabled, updatedAtEpochMillis = System.currentTimeMillis())
                                    scope.launch {
                                        try {
                                            store.save(updated)
                                            configurations = store.list(workspace.id)
                                            feedback = "${definition.type.title} configuration saved."
                                            preview = null
                                        } catch (error: Exception) { feedback = error.message ?: "Could not save engine." }
                                    }
                                })
                            }
                            Text("EXECUTION MODEL", color = EngineGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                definition.models.forEach { model ->
                                    FilterChip(selected = config.model == model, onClick = {
                                        val updated = config.copy(model = model, updatedAtEpochMillis = System.currentTimeMillis())
                                        scope.launch {
                                            try {
                                                store.save(updated)
                                                configurations = store.list(workspace.id)
                                                feedback = "Model changed to ${model.label}."
                                                preview = null
                                            } catch (error: Exception) { feedback = error.message ?: "Could not change model." }
                                        }
                                    }, label = { Text(model.label, fontSize = 9.sp) })
                                }
                            }
                            Text("EXECUTION CONTROL", color = EngineGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                EnterpriseEngineRunMode.entries.forEach { mode ->
                                    FilterChip(selected = config.runMode == mode, onClick = {
                                        val updated = config.copy(runMode = mode, updatedAtEpochMillis = System.currentTimeMillis())
                                        scope.launch {
                                            try {
                                                store.save(updated)
                                                configurations = store.list(workspace.id)
                                                feedback = "Execution mode changed to ${mode.label}."
                                                preview = null
                                            } catch (error: Exception) { feedback = error.message ?: "Could not change execution mode." }
                                        }
                                    }, label = { Text(mode.label, fontSize = 9.sp) })
                                }
                            }
                            Text("ENGINE DEVELOPMENT PROFILE", color = EngineGold, fontSize = 9.sp,
                                fontWeight = FontWeight.Bold)
                            androidx.compose.material3.OutlinedTextField(
                                value = profileNames[definition.type] ?: config.profileName,
                                onValueChange = { profileNames = profileNames + (definition.type to it.take(44)) },
                                modifier = Modifier.fillMaxWidth(), singleLine = true,
                                label = { Text("Profile name") }
                            )
                            androidx.compose.material3.OutlinedTextField(
                                value = developmentNotes[definition.type] ?: config.developmentNotes,
                                onValueChange = { developmentNotes = developmentNotes + (definition.type to it.take(160)) },
                                modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 3,
                                label = { Text("Development requirements / notes") }
                            )
                            Text("MAX RETRIES", color = EngineMuted, fontSize = 9.sp)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                (0..5).forEach { value ->
                                    FilterChip(selected = (retrySettings[definition.type] ?: config.maxRetries) == value,
                                        onClick = { retrySettings = retrySettings + (definition.type to value) },
                                        label = { Text(value.toString(), fontSize = 9.sp) })
                                }
                            }
                            Text("TIMEOUT", color = EngineMuted, fontSize = 9.sp)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(15, 30, 60, 120, 300).forEach { value ->
                                    FilterChip(selected = (timeoutSettings[definition.type] ?: config.timeoutSeconds) == value,
                                        onClick = { timeoutSettings = timeoutSettings + (definition.type to value) },
                                        label = { Text("${value}s", fontSize = 9.sp) })
                                }
                            }
                            Button(onClick = {
                                val updated = config.copy(
                                    profileName = profileNames[definition.type] ?: config.profileName,
                                    developmentNotes = developmentNotes[definition.type] ?: config.developmentNotes,
                                    maxRetries = retrySettings[definition.type] ?: config.maxRetries,
                                    timeoutSeconds = timeoutSettings[definition.type] ?: config.timeoutSeconds,
                                    updatedAtEpochMillis = System.currentTimeMillis()
                                )
                                val validation = EnterpriseEngineConfigurationValidator.validate(workspace.id, updated)
                                if (validation != null) feedback = validation
                                else scope.launch {
                                    try {
                                        store.save(updated)
                                        configurations = store.list(workspace.id)
                                        profileNames = profileNames - definition.type
                                        developmentNotes = developmentNotes - definition.type
                                        retrySettings = retrySettings - definition.type
                                        timeoutSettings = timeoutSettings - definition.type
                                        feedback = "Development profile saved for ${definition.type.title}."
                                        preview = null
                                    } catch (error: Exception) {
                                        feedback = error.message ?: "Could not save development profile."
                                    }
                                }
                            }, modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = EngineGold, contentColor = Color(0xFF17130B))) {
                                Text("SAVE DEVELOPMENT PROFILE", fontWeight = FontWeight.Bold)
                            }
                            Text("Permission scope: ${definition.permissionScope}", color = EngineMuted,
                                style = MaterialTheme.typography.bodySmall)
                            Button(onClick = {
                                try {
                                    preview = EnterpriseEngineRuntime.preparePreview(config)
                                    feedback = "Preview prepared. No external work was executed."
                                } catch (error: Exception) {
                                    feedback = error.message ?: "Enable the engine before previewing."
                                }
                            }, enabled = config.enabled, modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = EngineGold, contentColor = Color(0xFF17130B))) {
                                Text("PREPARE SAFE PREVIEW", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            preview?.let { item ->
                Surface(color = Color(0xFF202938), shape = RoundedCornerShape(10.dp)) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("ENGINE PREVIEW PLAN", color = EngineGold, fontWeight = FontWeight.Bold)
                        Text("${item.title} • ${item.model}", color = Color.White)
                        Text("Control: ${item.runMode}", color = EngineMuted, style = MaterialTheme.typography.bodySmall)
                        Text("Scope: ${item.permissionScope}", color = EngineMuted, style = MaterialTheme.typography.bodySmall)
                        Text("Profile: ${item.profileName} • Retries: ${item.maxRetries} • Timeout: ${item.timeoutSeconds}s",
                            color = EngineMuted, style = MaterialTheme.typography.bodySmall)
                        Text(item.explanation, color = EngineMuted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text("LOCAL EXECUTION LAB", color = EngineGold, fontSize = 11.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Text("Run deterministic operations against this workspace's fictional demo records. These actions stay on this device.",
                color = EngineMuted, style = MaterialTheme.typography.bodySmall)
            val dataConfig = configurations.firstOrNull { it.type == EnterpriseEngineType.DATA && it.enabled }
            val analyticsConfig = configurations.firstOrNull { it.type == EnterpriseEngineType.ANALYTICS && it.enabled }
            Button(
                onClick = {
                    scope.launch {
                        try {
                            val recordStore = EnterpriseDemoRecordStore(context)
                            val records = EnterpriseModuleId.entries.flatMap { module ->
                                recordStore.list(workspace.id, module)
                            }
                            val report = EnterpriseLocalEngineAdapters.validateRecords(workspace.id, records)
                            executionReport = "DATA VALIDATION • ${report.checked} checked • ${report.valid} valid • ${report.invalid} invalid"
                        } catch (error: Exception) {
                            executionReport = error.message ?: "Data validation failed."
                        }
                    }
                },
                enabled = dataConfig != null,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = EngineGold, contentColor = Color(0xFF17130B))
            ) { Text("RUN DATA VALIDATION", fontWeight = FontWeight.Bold) }
            Button(
                onClick = {
                    scope.launch {
                        try {
                            val recordStore = EnterpriseDemoRecordStore(context)
                            val records = EnterpriseModuleId.entries.flatMap { module ->
                                recordStore.list(workspace.id, module)
                            }
                            val report = EnterpriseLocalEngineAdapters.analyzeRecords(workspace.id, records)
                            executionReport = "ANALYTICS • ${report.total} records • ${report.open} open • ${report.inProgress} in progress • ${report.done} done"
                        } catch (error: Exception) {
                            executionReport = error.message ?: "Analytics execution failed."
                        }
                    }
                },
                enabled = analyticsConfig != null,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = EngineGold, contentColor = Color(0xFF17130B))
            ) { Text("RUN LOCAL ANALYTICS", fontWeight = FontWeight.Bold) }
            executionReport?.let { result ->
                Surface(color = Color(0xFF202938), shape = RoundedCornerShape(10.dp)) {
                    Text(result, Modifier.fillMaxWidth().padding(10.dp), color = Color.White,
                        style = MaterialTheme.typography.bodySmall)
                }
            }

            feedback?.let { Text(it, color = EngineGold, style = MaterialTheme.typography.bodySmall) }
            Text("Local prototype only. Configurations are app-private demo preferences, not encrypted tenant settings. No real AI models, connectors, code extensions, job queue or remote execution are installed.",
                color = EngineMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}
