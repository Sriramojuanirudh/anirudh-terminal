package com.anirudh.terminal

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private data class AutopilotChecklistItem(
    val id: String,
    val title: String,
    val detail: String,
    val done: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutopilotControlSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("anirudh_autopilot_tasks", Context.MODE_PRIVATE)
    }
    val checklist = remember(preferences) {
        mutableStateListOf(
            AutopilotChecklistItem("inspect", "Inspect current project status", "Review open pull requests, latest commits and CI results.", preferences.getBoolean("inspect", false)),
            AutopilotChecklistItem("failures", "Review build and test failures", "Collect failing job logs and identify reproducible causes.", preferences.getBoolean("failures", false)),
            AutopilotChecklistItem("plan", "Prepare a focused improvement plan", "Prioritize reliability, performance and user-visible defects.", preferences.getBoolean("plan", false)),
            AutopilotChecklistItem("verify", "Run verification before proposing changes", "Require automated checks and a physical-device test plan.", preferences.getBoolean("verify", false)),
            AutopilotChecklistItem("report", "Prepare a release report", "Summarize changes, risks, test evidence and approval requests.", preferences.getBoolean("report", false))
        )
    }
    val completed = checklist.count { it.done }
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    var githubStatus by remember { mutableStateOf<PublicGitHubSnapshot?>(null) }
    var githubError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF151B26),
        contentColor = Color(0xFFF4F0E8)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("ANIRUDH AUTOPILOT", color = Color(0xFFD8B56D), style = MaterialTheme.typography.labelLarge)
            Text("Project control center", style = MaterialTheme.typography.headlineSmall)
            Text(
                "A local development dashboard with durable task progress and opt-in public repository monitoring.",
                color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodyMedium
            )

            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202938))) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = Color(0xFF3A3020), shape = RoundedCornerShape(50)) {
                            Text("LOCAL + READ ONLY", color = Color(0xFFD8B56D), modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall)
                        }
                        Text("No remote agent connected", color = Color(0xFFE1E5EC), style = MaterialTheme.typography.labelMedium)
                    }
                    Text(
                        "Task progress is saved on this device. GitHub monitoring reads public repository metadata only when you tap refresh. This app still does not edit source code, run workflows, call an AI model or execute background development jobs.",
                        color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("PERSISTENT TASK QUEUE", color = Color(0xFFD8B56D), style = MaterialTheme.typography.labelLarge)
                Text("$completed / ${checklist.size} complete", color = Color(0xFFC8CFD9), style = MaterialTheme.typography.labelMedium)
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 310.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                itemsIndexed(checklist, key = { _, item -> item.id }) { index, item ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202938))) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.done,
                                onCheckedChange = { checked ->
                                    checklist[index] = item.copy(done = checked)
                                    preferences.edit().putBoolean(item.id, checked).apply()
                                }
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(item.title, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                Text(item.detail, color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    checklist.indices.forEach { index ->
                        val item = checklist[index]
                        checklist[index] = item.copy(done = false)
                        preferences.edit().putBoolean(item.id, false).apply()
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("RESET LOCAL TASK PROGRESS")
            }

            Text("PUBLIC GITHUB MONITOR", color = Color(0xFFD8B56D), style = MaterialTheme.typography.labelLarge)
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202938))) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sriramojuanirudh / anirudh-terminal", color = Color.White, style = MaterialTheme.typography.titleSmall)
                    Text("Manual refresh • Public metadata only • No GitHub token stored or transmitted", color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = {
                            scope.launch {
                                isRefreshing = true
                                githubError = null
                                try {
                                    githubStatus = PublicGitHubMonitor.fetch()
                                } catch (error: Exception) {
                                    githubError = error.message ?: "Could not retrieve public GitHub status."
                                } finally {
                                    isRefreshing = false
                                }
                            }
                        },
                        enabled = !isRefreshing,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD8B56D), contentColor = Color(0xFF17130B))
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(color = Color(0xFF17130B), strokeWidth = 2.dp)
                        } else {
                            Text("REFRESH PUBLIC GITHUB STATUS")
                        }
                    }
                    githubStatus?.let { status ->
                        Text("OPEN PULL REQUESTS: ${status.openPullRequests}", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                        Text("LATEST WORKFLOW: ${status.workflowName}", color = Color(0xFFD8B56D), style = MaterialTheme.typography.bodyMedium)
                        Text("STATUS: ${status.workflowStatus} • CONCLUSION: ${status.workflowConclusion ?: "not reported"}", color = Color(0xFFE1E5EC), style = MaterialTheme.typography.bodySmall)
                        Text("UPDATED: ${status.updatedAt ?: "not reported"}", color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodySmall)
                    }
                    githubError?.let {
                        Text("GitHub check failed: $it", color = Color(0xFFF08A86), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Text(
                "Safety policy: monitoring is read-only. Source changes, pull-request creation, merges, releases, payments and destructive actions remain behind explicit authorization. The installed Android app cannot safely rewrite its own APK.",
                color = Color(0xFFA5ADBA), style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
