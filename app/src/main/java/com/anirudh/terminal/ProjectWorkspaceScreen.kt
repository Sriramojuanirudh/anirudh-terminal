package com.anirudh.terminal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val WorkspaceGreen = Color(0xFFD8B56D)
private val WorkspacePanel = Color(0xFF151B26)
private val WorkspaceMuted = Color(0xFFA5ADBA)

@Composable
internal fun ProjectWorkspaceScreen() {
    val context = LocalContext.current
    val store = remember(context) { ProjectWorkspaceStore(File(context.filesDir, "projects")) }
    var refresh by remember { mutableIntStateOf(0) }
    var selectedProject by rememberSaveable { mutableStateOf<String?>(null) }
    var currentDirectory by rememberSaveable { mutableStateOf("") }
    var newProjectName by rememberSaveable { mutableStateOf("") }
    var newEntryName by rememberSaveable { mutableStateOf("") }
    var editorPath by rememberSaveable { mutableStateOf<String?>(null) }
    var editorText by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf("Projects stay on this device.") }
    var showCreateProject by rememberSaveable { mutableStateOf(false) }
    var projects by remember { mutableStateOf<List<String>>(emptyList()) }
    var entries by remember { mutableStateOf<List<WorkspaceEntry>>(emptyList()) }
    var projectsLoading by remember { mutableStateOf(false) }
    var entriesLoading by remember { mutableStateOf(false) }
    var buildProfile by remember(selectedProject) { mutableStateOf<ProjectBuildProfile?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(refresh) {
        projectsLoading = true
        val result = withContext(Dispatchers.IO) { runCatching { store.listProjects() } }
        result.onSuccess { projects = it }.onFailure { status = it.message ?: "Could not load projects." }
        projectsLoading = false
    }
    LaunchedEffect(refresh, selectedProject, currentDirectory) {
        val project = selectedProject
        if (project == null) {
            entries = emptyList()
        } else {
            entriesLoading = true
            val result = withContext(Dispatchers.IO) {
                runCatching { store.listEntries(project, currentDirectory) }
            }
            result.onSuccess { entries = it }.onFailure { status = it.message ?: "Could not load this folder." }
            entriesLoading = false
        }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DeviceStorageBackupPanel()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("YOUR PROJECTS", color = WorkspaceGreen, fontSize = 11.sp, letterSpacing = 1.4.sp)
                Text("A clean space for your code and files", color = Color.White, fontSize = 16.sp)
            }
            TextButton(onClick = { showCreateProject = true }) { Text("+ PROJECT", color = WorkspaceGreen) }
        }

        if (selectedProject == null) {
            Text("PROJECT LIBRARY", color = WorkspaceMuted, fontSize = 10.sp, letterSpacing = 1.2.sp)
            if (projectsLoading && projects.isEmpty()) {
                Text("Loading projects…", color = WorkspaceMuted, fontSize = 12.sp)
            } else if (projects.isEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = WorkspacePanel)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Start your first project", color = Color.White)
                        Text("Create a project to organise folders, edit text files and work from your local terminal.", color = WorkspaceMuted, fontSize = 12.sp)
                        Button(onClick = { showCreateProject = true }) { Text("CREATE FIRST PROJECT") }
                    }
                }
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(projects, key = { it }) { project ->
                        Card(
                            Modifier.fillMaxWidth().clickable {
                                selectedProject = project
                                currentDirectory = ""
                                editorPath = null
                            },
                            colors = CardDefaults.cardColors(containerColor = WorkspacePanel),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Text("▣  $project", color = Color.White)
                                Text("Open project", color = WorkspaceMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = {
                    selectedProject = null
                    currentDirectory = ""
                    editorPath = null
                }) { Text("‹ ALL PROJECTS", color = WorkspaceGreen) }
                TextButton(onClick = {
                    currentDirectory = currentDirectory.substringBeforeLast('/', "")
                    editorPath = null
                }, enabled = currentDirectory.isNotEmpty()) { Text("↑ UP", color = WorkspaceGreen) }
            }
            Text(selectedProject + if (currentDirectory.isBlank()) "" else "/$currentDirectory",
                color = Color.White, fontSize = 13.sp)
            if (currentDirectory.isBlank() && editorPath == null) {
                OutlinedButton(
                    onClick = {
                        val project = selectedProject ?: return@OutlinedButton
                        scope.launch {
                            status = "Analysing project files…"
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    store.listEntries(project)
                                        .filterNot { it.isDirectory }
                                        .map { it.relativePath }
                                }
                            }
                            result.onSuccess { buildProfile = ProjectBuildDetector.detect(it); status = "Project analysis complete." }
                                .onFailure { status = it.message ?: "Project analysis failed." }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("ANALYSE PROJECT BUILD") }
                buildProfile?.let { profile ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = WorkspacePanel),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(profile.title, color = WorkspaceGreen, fontSize = 13.sp)
                            Text(
                                if (profile.detectedFiles.isEmpty()) "No recognised manifest found."
                                else "Detected: ${profile.detectedFiles.joinToString()}",
                                color = WorkspaceMuted,
                                fontSize = 10.sp
                            )
                            profile.suggestedNextSteps.forEach { step ->
                                Text("• $step", color = Color.White, fontSize = 11.sp)
                            }
                            Text(
                                "Read-only analysis. No commands, installs or project scripts were executed.",
                                color = WorkspaceMuted,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newEntryName,
                    onValueChange = { newEntryName = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("File or folder name") }
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    TextButton(onClick = {
                        val project = selectedProject ?: return@TextButton
                        val path = joinWorkspacePath(currentDirectory, newEntryName)
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { runCatching { store.createFile(project, path) } }
                            result.onSuccess { status = "File created."; newEntryName = ""; refresh++ }
                                .onFailure { status = it.message ?: "Could not create file." }
                        }
                    }, enabled = newEntryName.isNotBlank()) { Text("FILE", color = WorkspaceGreen) }
                    TextButton(onClick = {
                        val project = selectedProject ?: return@TextButton
                        val path = joinWorkspacePath(currentDirectory, newEntryName)
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { runCatching { store.createDirectory(project, path) } }
                            result.onSuccess { status = "Folder created."; newEntryName = ""; refresh++ }
                                .onFailure { status = it.message ?: "Could not create folder." }
                        }
                    }, enabled = newEntryName.isNotBlank()) { Text("FOLDER", color = WorkspaceGreen) }
                }
            }
            if (entriesLoading && entries.isEmpty()) {
                Text("Loading folder…", color = WorkspaceMuted, fontSize = 12.sp)
            }
            if (editorPath == null) {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(entries, key = { it.relativePath }) { entry ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                if (entry.isDirectory) {
                                    currentDirectory = entry.relativePath
                                } else {
                                    val project = selectedProject ?: return@clickable
                                    scope.launch {
                                        status = "Opening file…"
                                        val result = withContext(Dispatchers.IO) {
                                            runCatching { store.readText(project, entry.relativePath) }
                                        }
                                        result.onSuccess { editorPath = entry.relativePath; editorText = it; status = "File opened." }
                                            .onFailure { status = it.message ?: "Unable to open file." }
                                    }
                                }
                            }.padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text((if (entry.isDirectory) "▸  " else "▤  ") + entry.name,
                                color = if (entry.isDirectory) WorkspaceGreen else Color.White, fontSize = 13.sp)
                            Text(if (entry.isDirectory) "FOLDER" else formatWorkspaceBytes(entry.sizeBytes),
                                color = WorkspaceMuted, fontSize = 10.sp)
                        }
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(editorPath!!.substringAfterLast('/'), color = Color.White, fontSize = 12.sp)
                    TextButton(onClick = { editorPath = null }) { Text("CLOSE", color = WorkspaceMuted) }
                }
                OutlinedTextField(
                    value = editorText,
                    onValueChange = { editorText = it },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    label = { Text("UTF-8 text editor") },
                    minLines = 8
                )
                Button(onClick = {
                    val project = selectedProject ?: return@Button
                    val path = editorPath ?: return@Button
                    val content = editorText
                    scope.launch {
                        status = "Saving file…"
                        val result = withContext(Dispatchers.IO) {
                            runCatching { store.writeText(project, path, content) }
                        }
                        result.onSuccess { status = "File saved."; refresh++ }
                            .onFailure { status = it.message ?: "Unable to save file." }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("SAVE FILE") }
            }
        }
        Text(status, color = WorkspaceMuted, fontSize = 10.sp)
        Text("STORED ON THIS DEVICE  •  NO ROOT ACCESS", color = WorkspaceMuted, fontSize = 9.sp)
    }

    if (showCreateProject) {
        AlertDialog(
            onDismissRequest = { showCreateProject = false },
            title = { Text("Create project") },
            text = {
                OutlinedTextField(
                    value = newProjectName,
                    onValueChange = { newProjectName = it },
                    singleLine = true,
                    label = { Text("Project name") },
                    placeholder = { Text("my-first-app") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = newProjectName.trim()
                    scope.launch {
                        val result = withContext(Dispatchers.IO) { runCatching { store.createProject(name) } }
                        result.onSuccess {
                            status = "Project created."
                            selectedProject = it.name
                            currentDirectory = ""
                            newProjectName = ""
                            refresh++
                            showCreateProject = false
                        }.onFailure { status = it.message ?: "Could not create project." }
                    }
                }, enabled = newProjectName.isNotBlank()) { Text("CREATE") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateProject = false }) { Text("CANCEL") }
            }
        )
    }
}

private fun joinWorkspacePath(directory: String, name: String): String =
    if (directory.isBlank()) name.trim() else "$directory/${name.trim()}"

private fun formatWorkspaceBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> "${bytes / (1024 * 1024)} MB"
}
