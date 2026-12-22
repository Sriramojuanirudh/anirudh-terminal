package com.anirudh.terminal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anirudh.terminal.enterprise.EnterpriseStudioPreviewCatalog

private val StudioGold = Color(0xFFD8B56D)
private val StudioMuted = Color(0xFFA5ADBA)
private val StudioPanel = Color(0xFF151B26)
private val StudioSelected = Color(0xFF252D3A)

/** First navigation/dashboard slice. All displayed workspaces are fixed sample data. */
@Composable
fun EnterpriseStudioScreen(modifier: Modifier = Modifier) {
    val workspaces = EnterpriseStudioPreviewCatalog.workspaces
    var selectedWorkspaceId by rememberSaveable { mutableStateOf(workspaces.first().id) }
    val selectedWorkspace = workspaces.first { it.id == selectedWorkspaceId }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("ANIRUDH ENTERPRISE STUDIO", color = StudioGold, fontSize = 11.sp,
                letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold)
            Text("Shape business software around the way each company works.",
                color = Color.White, style = MaterialTheme.typography.titleLarge)
            Text("A modular business workspace builder inside ANIRUDH TERMINAL.",
                color = StudioMuted, style = MaterialTheme.typography.bodySmall)
        }

        Surface(color = Color(0xFF302719), shape = RoundedCornerShape(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("PREVIEW ENVIRONMENT", color = StudioGold, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                Text("SAMPLE DATA ONLY", color = StudioGold, fontSize = 9.sp)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("COMPANY WORKSPACES", color = Color.White, fontSize = 12.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text("Select an example to preview how an industry-specific workspace could be organized.",
                color = StudioMuted, style = MaterialTheme.typography.bodySmall)
            workspaces.forEach { workspace ->
                val selected = workspace.id == selectedWorkspaceId
                Card(
                    onClick = { selectedWorkspaceId = workspace.id },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) StudioSelected else StudioPanel
                    ),
                    border = if (selected) BorderStroke(1.dp, StudioGold) else null
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(workspace.name, color = Color.White, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f))
                            Text(workspace.industry.uppercase(), color = StudioGold, fontSize = 9.sp)
                        }
                        Text(workspace.description, color = StudioMuted,
                            style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${workspace.enabledModuleCount} illustrative modules  •  ${if (selected) "SELECTED" else "TAP TO PREVIEW"}",
                            color = if (selected) StudioGold else StudioMuted, fontSize = 9.sp
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = StudioPanel)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("WORKSPACE PREVIEW", color = StudioGold, fontSize = 10.sp,
                    letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                Text(selectedWorkspace.name, color = Color.White,
                    style = MaterialTheme.typography.titleMedium)
                Text(selectedWorkspace.description, color = StudioMuted)
                Text("Planned building blocks", color = Color.White, fontWeight = FontWeight.SemiBold)
                listOf(
                    "Company profile and departments",
                    "Configurable business modules",
                    "Forms, records and dashboards",
                    "Approval workflows and team access"
                ).forEach { item ->
                    Text("•  $item", color = StudioMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Text(
            "This first screen is a navigation and design prototype. Workspace creation, employee accounts, real records, backend synchronization and permissions are not connected yet. Do not enter real company information.",
            color = StudioMuted, style = MaterialTheme.typography.bodySmall
        )
    }
}
