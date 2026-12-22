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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anirudh.terminal.enterprise.EnterpriseCapability
import com.anirudh.terminal.enterprise.EnterpriseIndustry
import com.anirudh.terminal.enterprise.EnterpriseWorkspace
import com.anirudh.terminal.enterprise.EnterpriseWorkspaceDraft
import com.anirudh.terminal.enterprise.EnterpriseWorkspaceStore
import com.anirudh.terminal.enterprise.EnterpriseWorkspaceValidator

private val StudioGold = Color(0xFFD8B56D)
private val StudioMuted = Color(0xFFA5ADBA)
private val StudioPanel = Color(0xFF151B26)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnterpriseStudioScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember(context) { EnterpriseWorkspaceStore(context) }
    var workspaces by remember { mutableStateOf(store.list()) }
    var selectedIndustry by remember { mutableStateOf(EnterpriseIndustry.RETAIL) }
    var companyName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var requirements by remember { mutableStateOf(setOf(EnterpriseCapability.INVENTORY, EnterpriseCapability.ANALYTICS)) }
    var feedback by remember { mutableStateOf<String?>(null) }

    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("ANIRUDH ENTERPRISE STUDIO", color = StudioGold, fontSize = 11.sp,
                letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold)
            Text("Build a workspace around how a company operates.",
                color = Color.White, style = MaterialTheme.typography.titleLarge)
            Text("Configure a local demo workspace and record its first requirements.",
                color = StudioMuted, style = MaterialTheme.typography.bodySmall)
        }
        Surface(color = Color(0xFF302719), shape = RoundedCornerShape(10.dp)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("LOCAL PREVIEW • SAMPLE DATA ONLY", color = StudioGold, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                Text("No cloud account, employee records, billing or company backend is connected. Use fictional demo details only.",
                    color = Color(0xFFE7DCC8), style = MaterialTheme.typography.bodySmall)
            }
        }
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = StudioPanel)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("CREATE A DEMO WORKSPACE", color = StudioGold, fontSize = 11.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                OutlinedTextField(value = companyName, onValueChange = { companyName = it.take(64); feedback = null },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Fictional company name") },
                    placeholder = { Text("Example: Northstar Retail") })
                Text("INDUSTRY", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    EnterpriseIndustry.entries.forEach { industry ->
                        FilterChip(selected = selectedIndustry == industry, onClick = { selectedIndustry = industry },
                            label = { Text(industry.label, fontSize = 11.sp) })
                    }
                }
                OutlinedTextField(value = description, onValueChange = { description = it.take(240); feedback = null },
                    modifier = Modifier.fillMaxWidth(), label = { Text("What does this demo company do?") },
                    placeholder = { Text("A short description (optional)") }, minLines = 2, maxLines = 3)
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
                Button(onClick = {
                    val draft = EnterpriseWorkspaceDraft(companyName, selectedIndustry, description, requirements)
                    val error = EnterpriseWorkspaceValidator.validate(draft)
                    if (error != null) feedback = error
                    else runCatching { store.create(draft) }
                        .onSuccess {
                            workspaces = store.list()
                            companyName = ""
                            description = ""
                            feedback = "Demo workspace created and saved on this device."
                        }
                        .onFailure { feedback = it.message ?: "Could not save this demo workspace." }
                }, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioGold, contentColor = Color(0xFF17130B))) {
                    Text("CREATE LOCAL DEMO WORKSPACE", fontWeight = FontWeight.Bold)
                }
                feedback?.let { Text(it,
                    color = if (it.startsWith("Demo workspace")) StudioGold else Color(0xFFFFB4AB),
                    style = MaterialTheme.typography.bodySmall) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("YOUR LOCAL DEMO WORKSPACES (" + workspaces.size + ")", color = Color.White,
                fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            if (workspaces.isEmpty()) Text("No demo workspaces yet. Create one above to see its requirements here.",
                color = StudioMuted, style = MaterialTheme.typography.bodySmall)
            workspaces.forEach { workspace ->
                WorkspaceCard(workspace) {
                    if (store.delete(workspace.id)) workspaces = store.list()
                }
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
        Text("Prototype boundary: workspaces are stored only in this app's private local preferences. This is not encrypted multi-tenant storage, cloud backup or an employee access system. Do not use real business or personal data.",
            color = StudioMuted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun WorkspaceCard(workspace: EnterpriseWorkspace, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = StudioPanel),
        border = BorderStroke(1.dp, Color(0xFF252D3A))) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                Text(workspace.name, color = Color.White, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                Text(workspace.industry.label.uppercase(), color = StudioGold, fontSize = 9.sp)
            }
            if (workspace.description.isNotBlank()) Text(workspace.description, color = StudioMuted,
                style = MaterialTheme.typography.bodySmall)
            Text("Requirements: " + workspace.requirements.joinToString { it.label },
                color = StudioMuted, style = MaterialTheme.typography.bodySmall)
            Text("LOCAL DEMO • " + workspace.requirements.size + " REQUIREMENTS", color = StudioGold, fontSize = 9.sp)
            TextButton(onClick = onDelete) { Text("DELETE DEMO WORKSPACE", color = Color(0xFFFFB4AB), fontSize = 10.sp) }
        }
    }
}
