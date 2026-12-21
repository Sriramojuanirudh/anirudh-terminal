package com.anirudh.terminal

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private data class AutopilotChecklistItem(val title: String, val detail: String, val done: Boolean = false)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutopilotControlSheet(onDismiss: () -> Unit) {
    val checklist = remember {
        mutableStateListOf(
            AutopilotChecklistItem("Inspect current project status", "Review open pull requests, latest commits and CI results."),
            AutopilotChecklistItem("Review build and test failures", "Collect failing job logs and identify reproducible causes."),
            AutopilotChecklistItem("Prepare a focused improvement plan", "Prioritize reliability, performance and user-visible defects."),
            AutopilotChecklistItem("Run verification before proposing changes", "Require automated checks and a physical-device test plan."),
            AutopilotChecklistItem("Prepare a release report", "Summarize changes, risks, test evidence and approval requests.")
        )
    }
    val completed = checklist.count { it.done }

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
                "An in-app foundation for managing the Anirudh Terminal development lifecycle.",
                color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodyMedium
            )

            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202938))) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = Color(0xFF3A3020), shape = RoundedCornerShape(50)) {
                            Text("LOCAL MODE", color = Color(0xFFD8B56D), modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall)
                        }
                        Text("No remote agent connected", color = Color(0xFFE1E5EC), style = MaterialTheme.typography.labelMedium)
                    }
                    Text(
                        "This build can display and track a local checklist. It does not yet edit source code, run GitHub workflows, call an AI model, or operate in the background.",
                        color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("DEVELOPMENT CHECKLIST", color = Color(0xFFD8B56D), style = MaterialTheme.typography.labelLarge)
                Text("$completed / ${checklist.size} complete", color = Color(0xFFC8CFD9), style = MaterialTheme.typography.labelMedium)
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 310.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                itemsIndexed(checklist, key = { _, item -> item.title }) { index, item ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202938))) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.done,
                                onCheckedChange = { checked -> checklist[index] = item.copy(done = checked) }
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(item.title, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                Text(item.detail, color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            OutlinedButton(onClick = { checklist.indices.forEach { checklist[it] = checklist[it].copy(done = false) } }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("RESET LOCAL CHECKLIST")
            }
            Text(
                "Safety policy: source changes, pull-request creation, merges, releases, payments and destructive actions must remain behind explicit authorization. The installed Android app cannot safely rewrite its own APK.",
                color = Color(0xFFA5ADBA), style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
