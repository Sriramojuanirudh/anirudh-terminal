package com.anirudh.terminal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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

private data class AgentExample(val command: String, val title: String, val explanation: String)

private val agentExamples = listOf(
    AgentExample("pwd", "Show my current folder", "Prints the folder the shell is currently working in. It does not change any files."),
    AgentExample("ls", "List files and folders", "Shows names of items in the current folder. It does not open, edit or delete them."),
    AgentExample("whoami", "Show the current account", "Prints the account name used by this app's local shell. It does not grant extra permissions."),
    AgentExample("date", "Show date and time", "Prints the device's current date and time."),
    AgentExample("uname -a", "Show Android kernel details", "Prints system and kernel information. Android is not identical to desktop Linux."),
    AgentExample("echo Hello, world!", "Print a message", "Prints the words after echo. Change the message to experiment safely.")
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
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Text("⌘", fontSize = 18.sp) },
                    label = { Text("Terminal") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Text("▤", fontSize = 18.sp) },
                    label = { Text("Learn") }
                )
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
                    Text(if (selectedTab == 0) "ANDROID DEVELOPER ENVIRONMENT" else "BEGINNER TO DEVELOPER",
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
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    item { TerminalLearningScreen() }
                }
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
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
            Text("A−", color = Green, fontSize = 16.sp)
        }
        Text("${model.fontSize} dp", color = Color.White, fontSize = 12.sp)
        OutlinedButton(onClick = model::increaseFontSize, modifier = Modifier.heightIn(min = 44.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
            Text("A+", color = Green, fontSize = 16.sp)
        }
        TextButton(onClick = model::resetFontSize, modifier = Modifier.heightIn(min = 44.dp)) {
            Text("RESET", color = Muted, fontSize = 10.sp)
        }
    }
    Surface(color = Color.Black, shape = RoundedCornerShape(12.dp),
        modifier = terminalAreaModifier.fillMaxWidth()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context -> TerminalView(context, null).also(model::attach) },
            update = model::attach,
            onRelease = model::detach
        )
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
    var selected by remember { mutableStateOf<AgentExample?>(null) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        contentColor = Color.White
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("ANIRUDH AGENT", color = Green, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Text("Your local terminal guide", style = MaterialTheme.typography.headlineSmall)
            Text("Offline helper • No account • No network • No root",
                color = Muted, style = MaterialTheme.typography.bodySmall)
            Text("Choose a beginner-safe example. The agent explains it first; nothing runs until you press the confirmation button.",
                color = Color(0xFFD5DFEA), style = MaterialTheme.typography.bodyMedium)
            agentExamples.forEach { example ->
                OutlinedButton(
                    onClick = { selected = example },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                        Text(example.title)
                        Text(example.command, color = Green, fontSize = 11.sp)
                    }
                }
            }
            selected?.let { example ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17263A))) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("COMMAND PREVIEW", color = Green, fontSize = 10.sp)
                        Text(example.command, color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Text(example.explanation, color = Color(0xFFD5DFEA), style = MaterialTheme.typography.bodyMedium)
                        Text("This example only reads basic environment information or prints text.",
                            color = Muted, fontSize = 11.sp)
                        Button(
                            onClick = { onRunExample(example.command) },
                            enabled = connected,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color(0xFF07120D))
                        ) { Text(if (connected) "CONFIRM AND RUN IN TERMINAL" else "TERMINAL NOT CONNECTED") }
                    }
                }
            }
            Text("Safety boundary: this first agent version uses a fixed allowlist of examples. It cannot inspect private app data, use root, or execute arbitrary generated commands.",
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
        Row(Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(label, color = Muted, fontSize = 9.sp)
            Text(value, color = Green, fontSize = 9.sp)
        }
    }
}
