package com.anirudh.terminal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.anirudh.terminal.enterprise.EnterpriseCapability
import com.anirudh.terminal.enterprise.EnterpriseRecordsPanel
import com.anirudh.terminal.enterprise.EnterpriseWorkflowPanel
import com.anirudh.terminal.enterprise.EnterpriseEngineHubPanel
import com.anirudh.terminal.enterprise.EnterpriseIndustry
import com.anirudh.terminal.enterprise.EnterpriseModuleCatalog
import com.anirudh.terminal.enterprise.EnterpriseModuleConfigurationStore
import com.anirudh.terminal.enterprise.EnterpriseModuleDefinition
import com.anirudh.terminal.enterprise.EnterpriseModuleId
import com.anirudh.terminal.enterprise.EnterpriseWorkspace
import com.anirudh.terminal.enterprise.EnterpriseWorkspaceDraft
import com.anirudh.terminal.enterprise.EnterpriseWorkspaceStore
import com.anirudh.terminal.enterprise.EnterpriseWorkspaceValidator
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val StudioGold = Color(0xFFD8B56D)
private val StudioMuted = Color(0xFFA5ADBA)
private val StudioPanel = Color(0xFF151B26)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnterpriseStudioScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember(context) { EnterpriseWorkspaceStore(context) }
    val moduleStore = remember(context) { EnterpriseModuleConfigurationStore(context) }
    val scope = rememberCoroutineScope()
    var workspaces by remember { mutableStateOf(emptyList<EnterpriseWorkspace>()) }
    var selectedIndustry by remember { mutableStateOf(EnterpriseIndustry.RETAIL) }
    var companyName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var requirements by remember { mutableStateOf(setOf(EnterpriseCapability.INVENTORY, EnterpriseCapability.ANALYTICS)) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var storageError by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var editingWorkspaceId by remember { mutableStateOf<String?>(null) }
    var configuringWorkspaceId by remember { mutableStateOf<String?>(null) }
    var recordsWorkspaceId by remember { mutableStateOf<String?>(null) }
    var workflowsWorkspaceId by remember { mutableStateOf<String?>(null) }
    var engineHubWorkspaceId by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<EnterpriseWorkspace?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    fun resetForm() {
        editingWorkspaceId = null
        companyName = ""
        description = ""
        selectedIndustry = EnterpriseIndustry.RETAIL
        requirements = setOf(EnterpriseCapability.INVENTORY, EnterpriseCapability.ANALYTICS)
        feedback = null
    }

    fun refreshWorkspaces() {
        scope.launch {
            isLoading = true
            storageError = null
            try {
                workspaces = store.list()
            } catch (error: Exception) {
                storageError = error.message ?: "Could not load local workspaces."
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(store) {
        try {
            workspaces = store.list()
        } catch (error: Exception) {
            storageError = error.message ?: "Could not load local workspaces."
        } finally {
            isLoading = false
        }
    }

    val normalizedQuery = searchQuery.trim().lowercase(Locale.ROOT)
    val visibleWorkspaces = workspaces.filter { workspace ->
        normalizedQuery.isBlank() ||
            workspace.name.lowercase(Locale.ROOT).contains(normalizedQuery) ||
            workspace.industry.label.lowercase(Locale.ROOT).contains(normalizedQuery) ||
            workspace.description.lowercase(Locale.ROOT).contains(normalizedQuery) ||
            workspace.requirements.any { it.label.lowercase(Locale.ROOT).contains(normalizedQuery) }
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("ANIRUDH ENTERPRISE STUDIO", color = StudioGold, fontSize = 11.sp,
                letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold)
            Text("Shape business software around the way a company works.",
                color = Color.White, style = MaterialTheme.typography.titleLarge)
            Text("Create a workspace, define its needs and refine the configuration.",
                color = StudioMuted, style = MaterialTheme.typography.bodySmall)
        }

        Surface(color = Color(0xFF302719), shape = RoundedCornerShape(10.dp)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("LOCAL PREVIEW • FICTIONAL DATA ONLY", color = StudioGold, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                Text("No cloud account, employee records, billing or company backend is connected. Do not enter real business or personal data.",
                    color = Color(0xFFE7DCC8), style = MaterialTheme.typography.bodySmall)
            }
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = StudioPanel)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (editingWorkspaceId == null) "CREATE A DEMO WORKSPACE" else "EDIT DEMO WORKSPACE",
                    color = StudioGold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it.take(64); feedback = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Fictional company name") },
                    placeholder = { Text("Example: Northstar Retail") },
                    supportingText = { Text("\${companyName.trim().length}/48 characters") },
                    isError = companyName.trim().length > 48
                )
                Text("INDUSTRY", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    EnterpriseIndustry.entries.forEach { industry ->
                        FilterChip(selected = selectedIndustry == industry,
                            onClick = { selectedIndustry = industry; feedback = null },
                            label = { Text(industry.label, fontSize = 11.sp) })
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(240); feedback = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("What does this demo company do?") },
                    placeholder = { Text("A short description (optional)") },
                    minLines = 2,
                    maxLines = 3,
                    supportingText = { Text("\${description.length}/240 characters") }
                )
                Text("BUSINESS REQUIREMENTS", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    EnterpriseCapability.entries.forEach { capability ->
                        val checked = capability in requirements
                        FilterChip(selected = checked, onClick = {
                            requirements = if (checked) requirements - capability else requirements + capability
                            feedback = null
                        }, label = { Text(capability.label, fontSize = 10.sp) })
                    }
                }
                Button(
                    onClick = {
                        val draft = EnterpriseWorkspaceDraft(companyName, selectedIndustry, description, requirements)
                        val validationError = EnterpriseWorkspaceValidator.validate(draft)
                        if (validationError != null) {
                            feedback = validationError
                        } else {
                            val targetId = editingWorkspaceId
                            scope.launch {
                                isSaving = true
                                storageError = null
                                try {
                                    if (targetId == null) {
                                        store.create(draft)
                                        feedback = "Demo workspace created on this device."
                                    } else {
                                        store.update(targetId, draft)
                                            ?: error("This workspace no longer exists. Refresh and try again.")
                                        feedback = "Demo workspace updated."
                                    }
                                    workspaces = store.list()
                                    editingWorkspaceId = null
                                    companyName = ""
                                    description = ""
                                    requirements = setOf(EnterpriseCapability.INVENTORY, EnterpriseCapability.ANALYTICS)
                                } catch (error: Exception) {
                                    storageError = error.message ?: "Could not save this workspace."
                                } finally {
                                    isSaving = false
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioGold, contentColor = Color(0xFF17130B)
                    )
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.padding(end = 8.dp),
                            color = Color(0xFF17130B), strokeWidth = 2.dp)
                        Text("SAVING...")
                    } else {
                        Text(if (editingWorkspaceId == null) "CREATE LOCAL DEMO WORKSPACE"
                            else "SAVE WORKSPACE CHANGES", fontWeight = FontWeight.Bold)
                    }
                }
                if (editingWorkspaceId != null) {
                    TextButton(onClick = { resetForm() }, modifier = Modifier.fillMaxWidth()) {
                        Text("CANCEL EDIT", color = StudioMuted)
                    }
                }
                feedback?.let { Text(it, color = StudioGold, style = MaterialTheme.typography.bodySmall) }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("YOUR WORKSPACES (\${workspaces.size}/20)", color = Color.White,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = { refreshWorkspaces() }, enabled = !isLoading) {
                    Text("REFRESH", color = StudioGold, fontSize = 10.sp)
                }
            }
            OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Search workspaces") },
                placeholder = { Text("Name, industry or requirement") })
            if (isLoading) {
                CircularProgressIndicator(color = StudioGold)
            } else if (workspaces.isEmpty()) {
                Text("No demo workspaces yet. Create one above to start configuring it.",
                    color = StudioMuted, style = MaterialTheme.typography.bodySmall)
            } else if (visibleWorkspaces.isEmpty()) {
                Text("No workspace matches that search.", color = StudioMuted,
                    style = MaterialTheme.typography.bodySmall)
            }
            recordsWorkspaceId?.let { selectedId ->
                workspaces.firstOrNull { it.id == selectedId }?.let { selectedWorkspace ->
                    EnterpriseRecordsPanel(workspace = selectedWorkspace, moduleStore = moduleStore)
                }
            }
            workflowsWorkspaceId?.let { selectedId ->
            engineHubWorkspaceId?.let { selectedId ->
                workspaces.firstOrNull { it.id == selectedId }?.let { selectedWorkspace ->
                    EnterpriseEngineHubPanel(workspace = selectedWorkspace)
                }
            }
                workspaces.firstOrNull { it.id == selectedId }?.let { selectedWorkspace ->
                    EnterpriseWorkflowPanel(workspace = selectedWorkspace, moduleStore = moduleStore)
                }
            }
            configuringWorkspaceId?.let { selectedId ->
                workspaces.firstOrNull { it.id == selectedId }?.let { selectedWorkspace ->
                    ModuleConfigurator(
                        workspace = selectedWorkspace,
                        store = moduleStore,
                        onClose = { configuringWorkspaceId = null }
                    )
                }
            }
            visibleWorkspaces.forEach { workspace ->
                WorkspaceCard(workspace = workspace, onConfigureModules = {
                    configuringWorkspaceId = workspace.id
                }, onOpenRecords = {
                    recordsWorkspaceId = workspace.id
                }, onOpenWorkflows = {
                    workflowsWorkspaceId = workspace.id
                }, onEdit = {
                }, onOpenEngineHub = {
                    engineHubWorkspaceId = workspace.id
                }, onEdit = {
                    editingWorkspaceId = workspace.id
                    companyName = workspace.name
                    selectedIndustry = workspace.industry
                    description = workspace.description
                    requirements = workspace.requirements.toSet()
                    feedback = null
                }, onDelete = { pendingDelete = workspace })
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("INDUSTRY EXAMPLES", color = Color.White, fontSize = 11.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            listOf(
                "Retail" to "Inventory, billing, suppliers and sales analytics.",
                "Manufacturing" to "Production planning, quality checks and equipment.",
                "Technology" to "Projects, team operations, approvals and delivery."
            ).forEach { item ->
                Card(colors = CardDefaults.cardColors(containerColor = StudioPanel)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.first, color = StudioGold, fontWeight = FontWeight.SemiBold)
                        Text(item.second, color = StudioMuted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        storageError?.let {
            Surface(color = Color(0xFF3A2020), shape = RoundedCornerShape(10.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("WORKSPACE STORAGE ISSUE", color = Color(0xFFFFB4AB), fontWeight = FontWeight.Bold)
                    Text(it, color = Color(0xFFFFDAD6), style = MaterialTheme.typography.bodySmall)
                    Text("Saved data has not been intentionally cleared. Refresh after resolving the issue.",
                        color = Color(0xFFFFDAD6), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Text("Prototype boundary: workspaces are stored in this app's private local preferences. They are not encrypted multi-tenant records, cloud backups or an employee access system.",
            color = StudioMuted, style = MaterialTheme.typography.bodySmall)
    }

    pendingDelete?.let { workspace ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete demo workspace?") },
            text = { Text("This removes '\${workspace.name}' from this device. This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    scope.launch {
                        try {
                            val deleted = store.delete(workspace.id)
                            if (deleted) workspaces = store.list()
                            if (editingWorkspaceId == workspace.id) resetForm()
                        } catch (error: Exception) {
                            storageError = error.message ?: "Could not delete this workspace."
                        }
                    }
                }) { Text("DELETE", color = Color(0xFFB3261E)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("CANCEL") }
            }
        )
    }
}

@Composable
private fun WorkspaceCard(
    workspace: EnterpriseWorkspace,
    onConfigureModules: () -> Unit,
    onOpenRecords: () -> Unit,
    onOpenWorkflows: () -> Unit,
    onOpenWorkflows: () -> Unit,
    onOpenEngineHub: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = StudioPanel),
        border = BorderStroke(1.dp, Color(0xFF252D3A))) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                Text(workspace.name, color = Color.White, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                Text(workspace.industry.label.uppercase(), color = StudioGold, fontSize = 9.sp)
            }
            if (workspace.description.isNotBlank()) {
                Text(workspace.description, color = StudioMuted, style = MaterialTheme.typography.bodySmall)
            }
            Text("Requirements: " + workspace.requirements.joinToString { it.label },
                color = StudioMuted, style = MaterialTheme.typography.bodySmall)
            val created = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                .format(Date(workspace.createdAtEpochMillis))
            Text("LOCAL DEMO • CREATED $created", color = StudioGold, fontSize = 9.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)) {
                TextButton(onClick = onConfigureModules) { Text("CONFIGURE MODULES", color = StudioGold, fontSize = 10.sp) }
                TextButton(onClick = onOpenRecords) { Text("OPEN RECORDS", color = StudioGold, fontSize = 10.sp) }
                TextButton(onClick = onOpenWorkflows) { Text("WORKFLOWS", color = StudioGold, fontSize = 10.sp) }
                TextButton(onClick = onOpenWorkflows) { Text("WORKFLOWS", color = StudioGold, fontSize = 10.sp) }
                TextButton(onClick = onOpenEngineHub) { Text("ENGINE HUB", color = StudioGold, fontSize = 10.sp) }
                TextButton(onClick = onEdit) { Text("EDIT", color = StudioGold, fontSize = 10.sp) }
                TextButton(onClick = onDelete) {
                    Text("DELETE", color = Color(0xFFFFB4AB), fontSize = 10.sp)
                }
            }
        }
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModuleConfigurator(
    workspace: EnterpriseWorkspace,
    store: EnterpriseModuleConfigurationStore,
    onClose: () -> Unit
) {
    val definitions = EnterpriseModuleCatalog.forWorkspace(workspace)
    var enabledModules by remember(workspace.id) { mutableStateOf(emptySet<EnterpriseModuleId>()) }
    var isLoading by remember(workspace.id) { mutableStateOf(true) }
    var isSaving by remember(workspace.id) { mutableStateOf(false) }
    var error by remember(workspace.id) { mutableStateOf<String?>(null) }
    var feedback by remember(workspace.id) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(workspace.id, store) {
        isLoading = true
        error = null
        try {
            enabledModules = store.load(workspace)
        } catch (failure: Exception) {
            error = failure.message ?: "Could not load module configuration."
        } finally {
            isLoading = false
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = StudioPanel),
        border = BorderStroke(1.dp, StudioGold)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("BUSINESS MODULE CONFIGURATOR", color = StudioGold,
                        fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    Text(workspace.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onClose) { Text("CLOSE", color = StudioMuted) }
            }
            Text(
                "Enable only the business modules this workspace needs. These are reviewed app modules, not downloaded code.",
                color = StudioMuted, style = MaterialTheme.typography.bodySmall
            )
            if (isLoading) {
                CircularProgressIndicator(color = StudioGold)
            } else if (error != null) {
                Text(error ?: "Module configuration error.", color = Color(0xFFFFB4AB),
                    style = MaterialTheme.typography.bodySmall)
            } else if (definitions.isEmpty()) {
                Text("Select business requirements when editing this workspace to make modules available.",
                    color = StudioMuted, style = MaterialTheme.typography.bodySmall)
            } else {
                Text("${enabledModules.size} OF ${definitions.size} MODULES ENABLED",
                    color = StudioGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                definitions.forEach { definition ->
                    ModuleDefinitionRow(
                        definition = definition,
                        enabled = definition.id in enabledModules,
                        onToggle = {
                            enabledModules = if (definition.id in enabledModules) {
                                enabledModules - definition.id
                            } else {
                                enabledModules + definition.id
                            }
                            feedback = null
                        }
                    )
                }
                Button(
                    onClick = {
                        scope.launch {
                            isSaving = true
                            error = null
                            feedback = null
                            try {
                                enabledModules = store.save(workspace, enabledModules)
                                feedback = "Module configuration saved on this device."
                            } catch (failure: Exception) {
                                error = failure.message ?: "Could not save module configuration."
                            } finally {
                                isSaving = false
                            }
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioGold, contentColor = Color(0xFF17130B)
                    )
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(color = Color(0xFF17130B), strokeWidth = 2.dp)
                        Text("SAVING...")
                    } else {
                        Text("SAVE MODULE CONFIGURATION", fontWeight = FontWeight.Bold)
                    }
                }
            }
            feedback?.let { Text(it, color = StudioGold, style = MaterialTheme.typography.bodySmall) }
            Text(
                "Demo configuration only. Enabling a module does not yet create live records, execute workflows or connect employees.",
                color = StudioMuted, style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun ModuleDefinitionRow(
    definition: EnterpriseModuleDefinition,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        color = Color(0xFF202938),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(definition.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(definition.summary, color = StudioMuted, style = MaterialTheme.typography.bodySmall)
            }
            FilterChip(
                selected = enabled,
                onClick = onToggle,
                label = { Text(if (enabled) "ON" else "OFF", fontSize = 10.sp) }
            )
        }
    }
}
