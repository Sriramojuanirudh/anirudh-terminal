package com.anirudh.terminal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.termux.view.TerminalView

private val Background = Color(0xFF080D16)
private val Panel = Color(0xFF101A29)
private val Green = Color(0xFF65E6A5)
private val Muted = Color(0xFF91A3B8)

private data class AgentExample(
    val command: String,
    val title: String,
    val category: String,
    val explanation: String,
    val caution: String = "Read the command preview before running it."
)

private val agentExamples = listOf(
    AgentExample("pwd", "Show current directory", "Navigation", "Prints the shell's current working directory. It does not change files."),
    AgentExample("ls", "List visible items", "Files", "Lists names in the current directory. It does not open or modify them."),
    AgentExample("ls -la", "List files with details", "Files", "Shows hidden entries and basic file metadata in the current directory."),
    AgentExample("whoami", "Show shell account", "System", "Prints the account name used by this app's local shell."),
    AgentExample("id", "Inspect user and groups", "System", "Shows the current process user and group identifiers. It does not grant permissions."),
    AgentExample("date", "Show device date and time", "System", "Prints the date and time available to the local shell."),
    AgentExample("uname -a", "Inspect kernel information", "System", "Prints kernel and machine information. Android is not a desktop Linux distribution."),
    AgentExample("getprop ro.build.version.release", "Check Android version", "System", "Reads the Android release property exposed by the system."),
    AgentExample("df -h", "Check storage filesystems", "Storage", "Displays filesystem capacity and available space in a human-readable format."),
    AgentExample("cat /proc/meminfo", "Inspect memory summary", "System", "Reads the kernel's memory information file. Values describe system memory, not app-specific memory."),
    AgentExample("ps -A", "List running processes", "System", "Displays process information visible to this app. Android may restrict what can be seen."),
    AgentExample("uptime", "Check system uptime", "System", "Shows how long the system has been running, if the command is available."),
    AgentExample("echo Hello, world!", "Print a message", "Basics", "Prints text to the terminal. Change the words after echo to experiment."),
    AgentExample("printf 'Terminal ready\\n'", "Format terminal output", "Basics", "Prints a formatted line. The \\n sequence creates a new line.")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { TerminalHome() } }
    }
}

@Composable
private fun TerminalHome(model: TermuxTerminalViewModel = viewModel()) {
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var agentVisible by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = Background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { agentVisible = true },
                containerColor = Green,
                contentColor = Color(0xFF07120D),
                icon = { Text("✦", fontSize = 20.sp) },
                text = { Text("AGENT", letterSpacing = 1.sp) }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 },
                    icon = { Text("⌘", fontSize = 18.sp) }, label = { Text("Terminal") })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 },
                    icon = { Text("▤", fontSize = 18.sp) }, label = { Text("Learn") })
            }
        }
    ) { innerPadding ->
        Column(
            Modifier.fillMaxSize().background(Background).padding(innerPadding)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("ANIRUDH TERMINAL", color = Color.White, fontSize = 19.sp, letterSpacing = 1.sp)
                    Text(if (selectedTab == 0) "ANDROID DEVELOPER ENVIRONMENT" else "BEGINNER TO ADVANCED",
                        color = Green, fontSize = 9.sp, letterSpacing = 1.2.sp)
                }
                Surface(color = Panel, shape = RoundedCornerShape(50)) {
                    Text(if (selectedTab == 0) "LOCAL ENGINE" else "LEARNING PATH",
                        color = Green, fontSize = 9.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                }
            }
            if (selectedTab == 0) {
                TerminalPanel(model, Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) { item { TerminalLearningScreen() } }
            }
        }
    }

    if (agentVisible) {
        AgentBottomSheet(
            onDismiss = { agentVisible = false },
            connected = model.status == "CONNECTED",
            onRunExample = { command ->
                model.send((command + "\n").toByteArray(Charsets.UTF_8))
                selectedTab = 0
                agentVisible = false
            }
        )
    }
}

@Composable
private fun TerminalPanel(model: TermuxTerminalViewModel, terminalAreaModifier: Modifier) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        StatusChip("DEVICE", "ANDROID")
        StatusChip("SESSION", "LOCAL")
        StatusChip("SHELL", model.status)
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("TEXT SIZE", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = model::decreaseFontSize, modifier = Modifier.heightIn(min = 44.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) { Text("A−", color = Green, fontSize = 16.sp) }
        Text("${model.fontSize} dp", color = Color.White, fontSize = 12.sp)
        OutlinedButton(onClick = model::increaseFontSize, modifier = Modifier.heightIn(min = 44.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) { Text("A+", color = Green, fontSize = 16.sp) }
        TextButton(onClick = model::resetFontSize, modifier = Modifier.heightIn(min = 44.dp)) { Text("RESET", color = Muted, fontSize = 10.sp) }
    }
    Surface(color = Color.Black, shape = RoundedCornerShape(12.dp),
        modifier = terminalAreaModifier.fillMaxWidth()) {
        AndroidView(modifier = Modifier.fillMaxSize(),
            factory = { context -> TerminalView(context, null).also(model::attach) },
            update = model::attach, onRelease = model::detach)
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        TerminalKey("ESC", model.status == "CONNECTED") { model.send(byteArrayOf(27)) }
        TerminalKey("TAB", model.status == "CONNECTED") { model.send(byteArrayOf(9)) }
        TerminalKey("CTRL+C", model.status == "CONNECTED") { model.send(byteArrayOf(3)) }
        TerminalKey("CTRL+D", model.status == "CONNECTED") { model.send(byteArrayOf(4)) }
        TerminalKey("↑", model.status == "CONNECTED") { model.send(byteArrayOf(27, 91, 65)) }
        TerminalKey("↓", model.status == "CONNECTED") { model.send(byteArrayOf(27, 91, 66)) }
        TerminalKey("←", model.status == "CONNECTED") { model.send(byteArrayOf(27, 91, 68)) }
        TerminalKey("→", model.status == "CONNECTED") { model.send(byteArrayOf(27, 91, 67)) }
    }
    Text("Pinch to zoom • Android local shell • No root access", color = Muted, fontSize = 10.sp)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgentBottomSheet(onDismiss: () -> Unit, connected: Boolean, onRunExample: (String) -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("All") }
    var selected by remember { mutableStateOf<AgentExample?>(null) }
    val categories = listOf("All", "Basics", "Navigation", "Files", "System", "Storage")
    val filtered = agentExamples.filter { example ->
        (category == "All" || example.category == category) &&
            (search.isBlank() || example.title.contains(search, true) ||
                example.command.contains(search, true) || example.explanation.contains(search, true))
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Panel, contentColor = Color.White) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("ANIRUDH AGENT", color = Green, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Text("Local command coach", style = MaterialTheme.typography.headlineSmall)
            Text("Offline • Fixed safe-command library • No account • No root",
                color = Muted, style = MaterialTheme.typography.bodySmall)
            Text("Search by task or command. Select an entry to understand it, inspect its exact command, then approve execution yourself.",
                color = Color(0xFFD5DFEA), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = search, onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("What do you want to do?") },
                placeholder = { Text("Example: check storage") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Green, focusedLabelColor = Green,
                    cursorColor = Green, unfocusedBorderColor = Muted
                )
            )
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { item ->
                    FilterChip(selected = category == item, onClick = { category = item },
                        label = { Text(item) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Green,
                            selectedLabelColor = Color(0xFF07120D)))
                }
            }
            Text("${filtered.size} COMMAND GUIDES", color = Green, fontSize = 10.sp)
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 230.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered, key = { it.command }) { example ->
                    OutlinedButton(onClick = { selected = example }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                            Text(example.title)
                            Text(example.command, color = Green, fontSize = 11.sp)
                            Text(example.category, color = Muted, fontSize = 9.sp)
                        }
                    }
                }
            }
            if (filtered.isEmpty()) {
                Text("No matching guide yet. This offline agent only understands its built-in command library; it will not invent or run an unknown command.",
                    color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            selected?.let { example ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17263A))) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("REVIEW BEFORE EXECUTION", color = Green, fontSize = 10.sp)
                        Text(example.title, style = MaterialTheme.typography.titleMedium)
                        Text(example.command, color = Green, style = MaterialTheme.typography.bodyLarge)
                        Text(example.explanation, color = Color(0xFFD5DFEA), style = MaterialTheme.typography.bodyMedium)
                        Text(example.caution, color = Muted, fontSize = 11.sp)
                        Button(onClick = { onRunExample(example.command) }, enabled = connected,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color(0xFF07120D))) {
                            Text(if (connected) "APPROVE AND RUN THIS COMMAND" else "TERMINAL NOT CONNECTED")
                        }
                    }
                }
            }
            Text("Trust boundary: search only filters this reviewed library. Arbitrary text is never passed to the shell. The agent cannot read other apps' private data or elevate privileges.",
                color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun TerminalKey(label: String, enabled: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled, modifier = Modifier.heightIn(min = 44.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
        Text(label, color = if (enabled) Green else Muted, fontSize = 11.sp)
    }
}

@Composable
private fun StatusChip(label: String, value: String) {
    Surface(color = Panel, shape = RoundedCornerShape(8.dp)) {
        Row(Modifier.padding(horizontal = 9.dp, vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(label, color = Muted, fontSize = 9.sp)
            Text(value, color = Green, fontSize = 9.sp)
        }
    }
}
