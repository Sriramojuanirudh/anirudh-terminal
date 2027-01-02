package com.anirudh.terminal

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import com.termux.view.TerminalView
import com.anirudh.terminal.interfacepack.InterfacePackStudioScreen

private val Background = Color(0xFF090B10)
private val Panel = Color(0xFF151B26)
private val Green = Color(0xFFD8B56D)
private val Muted = Color(0xFFA5ADBA)

private data class MentorTip(
    val area: String, val problem: String, val example: String,
    val explanation: String, val fix: String
)

private val mentorTips = listOf(
    MentorTip("Syntax & Usability", "A command gives no visible feedback",
        "mkdir reports", "Many successful commands stay quiet. No output often means the command completed without an error.",
        "Check the exit code with echo $? in Bash/Zsh or \$LASTEXITCODE in PowerShell. Then verify with ls or Get-ChildItem."),
    MentorTip("Syntax & Usability", "Typos and case sensitivity",
        "ls Documents  versus  ls documents", "Linux and macOS paths are usually case-sensitive; Windows paths are commonly case-insensitive. A tiny spelling difference can point somewhere else.",
        "Use tab completion and copy the exact path from a listing. Check spelling and letter case."),
    MentorTip("Syntax & Usability", "A path contains spaces",
        "cd My Projects  (may be parsed as two arguments)", "The shell splits unquoted spaces into separate arguments.",
        "Quote the path: cd \"My Projects\". In PowerShell use Set-Location \"My Projects\". Tab completion also helps."),
    MentorTip("Syntax & Usability", "A command appears stuck",
        "ping example.com", "Some commands keep running until stopped or until a condition is met.",
        "Press Ctrl+C to interrupt. Use Ctrl+Z only when you understand job control; it suspends rather than safely ends a process."),
    MentorTip("Environment & Shells", "Syntax copied from the wrong shell",
        "PowerShell: Get-ChildItem   |   Bash/Zsh: ls -la", "PowerShell, CMD, Zsh and Bash have different variables, quoting, pipes and built-in commands. A command from a tutorial may not translate directly.",
        "Identify your shell first: \$PSVersionTable in PowerShell, echo \$SHELL in Zsh/Bash, or ver in CMD. Use documentation for that shell."),
    MentorTip("Environment & Shells", "PATH or command-not-found errors",
        "python --version  →  'command not found' / 'not recognized'", "The program may not be installed, or its executable folder may not be in PATH. Restarting a terminal may be needed after PATH changes.",
        "Check installation, then inspect PATH: \$env:Path in PowerShell, echo \$PATH in Bash/Zsh, or echo %PATH% in CMD. Prefer official installers and avoid random PATH edits."),
    MentorTip("Environment & Shells", "Works on one machine, fails on another",
        "python works on your laptop but not on a friend's", "Operating systems, shell versions, installed tools, permissions and path separators differ.",
        "Document prerequisites and versions. Use project-local environments, dependency lockfiles and scripts that detect the operating system."),
    MentorTip("Safety & Blind Execution", "Permanent deletion bypasses Trash",
        "rm -rf project/   |   Remove-Item -Recurse -Force project", "Command-line deletion usually bypasses the graphical Trash or Recycle Bin. A wrong path can destroy valuable data immediately.",
        "List the exact target first, use a narrow path, keep backups and avoid recursive force flags unless you have verified the target twice."),
    MentorTip("Safety & Blind Execution", "Copy-pasting an unknown command",
        "curl https://unknown.example/script.sh | sh", "This downloads and immediately executes remote code without giving you a chance to inspect it.",
        "Do not pipe unknown downloads into a shell. Read the source, verify the publisher and checksum where available, and understand every command before running it."),
    MentorTip("Safety & Blind Execution", "Misusing sudo or Administrator",
        "sudo some-command  |  Run PowerShell as Administrator", "Elevated commands can change system-wide files, security settings and permissions. More privilege makes mistakes more expensive.",
        "Use normal user permissions by default. Elevate only for a specific trusted task, inspect the command and close the elevated session afterward."),
    MentorTip("Performance & Workflow", "A runaway process consumes resources",
        "A script loops forever and CPU usage rises", "Unbounded loops, repeated builds or background jobs can drain battery, heat the device and make the terminal unresponsive.",
        "Start with bounded tests. Use Ctrl+C to interrupt a foreground task. Inspect processes with Task Manager, Get-Process or ps before stopping anything."),
    MentorTip("Performance & Workflow", "Caches and build files fill storage",
        "node_modules, .gradle, build or package caches grow over time", "Build tools and package managers keep downloaded dependencies and generated files. They can accumulate across projects.",
        "Check disk usage before deleting. Use the tool's documented cache-clean command, remove only known generated folders, and keep source files and backups."),
    MentorTip("Performance & Workflow", "Too many tools and configuration files",
        "Several shells, package managers, aliases and startup scripts conflict", "Over-customized PATH values and shell startup files make behavior hard to reproduce and debug.",
        "Keep one primary shell setup, document essential aliases, back up dotfiles and add tools only when a real workflow needs them.")
)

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
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFD8B56D),
                    onPrimary = Color(0xFF17130B),
                    secondary = Color(0xFFB99A60),
                    onSecondary = Color(0xFF17130B),
                    background = Color(0xFF090B10),
                    onBackground = Color(0xFFF4F0E8),
                    surface = Color(0xFF151B26),
                    onSurface = Color(0xFFF4F0E8),
                    surfaceVariant = Color(0xFF202938),
                    onSurfaceVariant = Color(0xFFC8CFD9),
                    outline = Color(0xFF465164),
                    error = Color(0xFFF08A86)
                )
            ) { ProfileGate { profile -> TerminalHome(profile) } }
        }
    }
}

@Composable
private fun TerminalHome(profile: LocalUserProfile, model: TermuxTerminalViewModel = viewModel()) {
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    val tabStateHolder = rememberSaveableStateHolder()
    // Keep Terminal plus a small number of recent workspaces warm without retaining every screen.
    var warmTabs by rememberSaveable { mutableStateOf(listOf(0)) }
    var agentVisible by rememberSaveable { mutableStateOf(false) }
    var autopilotVisible by rememberSaveable { mutableStateOf(false) }
    var commandGuideVisible by rememberSaveable { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val maxWarmTabs = remember(context) {
        val manager = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        if (manager.isLowRamDevice) 1 else 2
    }
    // Include the destination in the same composition as the tab click; do not wait for an effect.
    val composedTabs = WorkspaceTabWarmCache.update(warmTabs, selectedTab, maxWarmTabs)
    val agentPositionPrefs = remember(context) {
        context.getSharedPreferences("anirudh_agent_launcher", android.content.Context.MODE_PRIVATE)
    }
    var agentOffsetX by rememberSaveable {
        mutableFloatStateOf(agentPositionPrefs.getFloat("offset_x", 0f))
    }
    var agentOffsetY by rememberSaveable {
        mutableFloatStateOf(agentPositionPrefs.getFloat("offset_y", 0f))
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(selectedTab) {
        warmTabs = WorkspaceTabWarmCache.update(warmTabs, selectedTab, maxWarmTabs)
        model.setTerminalVisible(selectedTab == 0)
        WorkspacePerformanceDiagnostics.finishAfterNextFrame(context, selectedTab)
    }
    LaunchedEffect(Unit) {
        TerminalNotifications.ensureChannels(context)
        val request = PeriodicWorkRequestBuilder<WeeklyQualityCheckWorker>(24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WeeklyQualityCheckWorker.UNIQUE_WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request
        )
        val learningReview = PeriodicWorkRequestBuilder<WeeklyLearningReviewWorker>(7, TimeUnit.DAYS)
            .setInitialDelay(7, TimeUnit.DAYS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WeeklyLearningReviewWorker.UNIQUE_WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, learningReview
        )
    }
    val enableNotifications = {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    BoxWithConstraints {
        val maxDragX = with(androidx.compose.ui.platform.LocalDensity.current) {
            (maxWidth - 76.dp).coerceAtLeast(0.dp).toPx()
        }
        val maxDragY = with(androidx.compose.ui.platform.LocalDensity.current) {
            (maxHeight - 160.dp).coerceAtLeast(0.dp).toPx()
        }
        Scaffold(
        containerColor = Background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { agentVisible = true },
                modifier = Modifier
                    .offset { IntOffset(agentOffsetX.roundToInt(), agentOffsetY.roundToInt()) }
                    .pointerInput(maxDragX, maxDragY) {
                        detectDragGestures(
                            onDragEnd = {
                                agentPositionPrefs.edit()
                                    .putFloat("offset_x", agentOffsetX)
                                    .putFloat("offset_y", agentOffsetY)
                                    .apply()
                            },
                            onDragCancel = {
                                agentPositionPrefs.edit()
                                    .putFloat("offset_x", agentOffsetX)
                                    .putFloat("offset_y", agentOffsetY)
                                    .apply()
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            agentOffsetX = (agentOffsetX + dragAmount.x).coerceIn(-maxDragX, 0f)
                            agentOffsetY = (agentOffsetY + dragAmount.y).coerceIn(-maxDragY, 0f)
                        }
                    },
                containerColor = Color(0xFF0B101A),
                contentColor = Green,
            ) {
                Text("A✦", color = Green, fontSize = 21.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Black)
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Panel, tonalElevation = 8.dp) {
                NavigationBarItem(selected = selectedTab == 0, onClick = {
                        WorkspacePerformanceDiagnostics.beginTabSwitch(context, selectedTab, 0)
                        selectedTab = 0
                    },
                    icon = { Text("⌘", fontSize = 18.sp) }, label = { Text("Terminal") })
                NavigationBarItem(selected = selectedTab == 1, onClick = {
                        WorkspacePerformanceDiagnostics.beginTabSwitch(context, selectedTab, 1)
                        selectedTab = 1
                    },
                    icon = { Text("▤", fontSize = 18.sp) }, label = { Text("Learn") })
                NavigationBarItem(selected = selectedTab == 2, onClick = {
                        WorkspacePerformanceDiagnostics.beginTabSwitch(context, selectedTab, 2)
                        selectedTab = 2
                    },
                    icon = { Text("▣", fontSize = 18.sp) }, label = { Text("Projects") })
                NavigationBarItem(selected = selectedTab == 3, onClick = {
                        WorkspacePerformanceDiagnostics.beginTabSwitch(context, selectedTab, 3)
                        selectedTab = 3
                    },
                    icon = { Text("⌁", fontSize = 18.sp) }, label = { Text("Lab") })
                NavigationBarItem(selected = selectedTab == 4, onClick = {
                        WorkspacePerformanceDiagnostics.beginTabSwitch(context, selectedTab, 4)
                        selectedTab = 4
                    },
                    icon = { Text("▦", fontSize = 18.sp) }, label = { Text("Enterprise") })
                NavigationBarItem(selected = selectedTab == 5, onClick = {
                        WorkspacePerformanceDiagnostics.beginTabSwitch(context, selectedTab, 5)
                        selectedTab = 5
                    },
                    icon = { Text("◈", fontSize = 18.sp) }, label = { Text("Design") })
            }
        }
    ) { innerPadding ->
        Column(
            Modifier.fillMaxSize().background(Background).padding(innerPadding)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("ANIRUDH TERMINAL", color = Color.White, fontSize = 18.sp,
                            letterSpacing = 1.3.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        Text(
                            when (selectedTab) {
                                0 -> "YOUR PRIVATE DEVELOPER WORKSPACE"
                                1 -> "LEARN BY DOING • 60 MODULES"
                                2 -> "CREATE • BROWSE • EDIT"
                                3 -> "OFFLINE SIMULATION • ONLINE CONNECTIVITY"
                                4 -> "COMPANY WORKSPACES • CONFIGURABLE BUSINESS SOFTWARE"
                                else -> "IMPORT • SWITCH • MANAGE 3D INTERFACE PACKAGES"
                            },
                            color = Green, fontSize = 9.sp, letterSpacing = 1.sp
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Surface(color = Color(0xFF2B261B), shape = RoundedCornerShape(50)) {
                            Text("LOCAL • PRIVATE", color = Green, fontSize = 8.sp,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                        }
                        Text("@${profile.username}", color = Muted, fontSize = 9.sp)
                    }
                }
            }
            Button(
                onClick = { autopilotVisible = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD8B56D),
                    contentColor = Color(0xFF17130B)
                )
            ) {
                Text(
                    "✦  OPEN ANIRUDH AUTOPILOT",
                    fontSize = 12.sp,
                    letterSpacing = 0.8.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                // Terminal stays mounted to preserve the native session and view state.
                Box(Modifier.then(if (selectedTab == 0) Modifier.fillMaxSize() else Modifier.size(0.dp))) {
                    Column(Modifier.fillMaxSize()) {
                        TerminalPanel(model, Modifier.weight(1f))
                    }
                }
                if (1 in composedTabs) {
                    tabStateHolder.SaveableStateProvider(1) {
                        Box(Modifier.then(if (selectedTab == 1) Modifier.fillMaxSize() else Modifier.size(0.dp))) {
                            TerminalLearningScreen(
                                profile.id,
                                modifier = Modifier.fillMaxSize(),
                                onEnableNotifications = enableNotifications
                            )
                        }
                    }
                }
                if (2 in composedTabs) {
                    tabStateHolder.SaveableStateProvider(2) {
                        Box(Modifier.then(if (selectedTab == 2) Modifier.fillMaxSize() else Modifier.size(0.dp))) {
                            ProjectWorkspaceScreen()
                        }
                    }
                }
                if (3 in composedTabs) {
                    tabStateHolder.SaveableStateProvider(3) {
                        Box(Modifier.then(if (selectedTab == 3) Modifier.fillMaxSize() else Modifier.size(0.dp))) {
                            NetworkLabScreen()
                        }
                    }
                }
                if (4 in composedTabs) {
                    tabStateHolder.SaveableStateProvider(4) {
                        Box(Modifier.then(if (selectedTab == 4) Modifier.fillMaxSize() else Modifier.size(0.dp))) {
                            EnterpriseStudioScreen(modifier = Modifier.fillMaxSize())
                        }
                    }
                }
                if (5 in composedTabs) {
                    tabStateHolder.SaveableStateProvider(5) {
                        Box(Modifier.then(if (selectedTab == 5) Modifier.fillMaxSize() else Modifier.size(0.dp))) {
                            InterfacePackStudioScreen(modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
        }
    }

    if (agentVisible) {
        PremiumAgentSheet(
            onDismiss = { agentVisible = false },
            onOpenCommandGuide = {
                agentVisible = false
                commandGuideVisible = true
            }
        )
    }

    if (commandGuideVisible) {
        AgentBottomSheet(
            onDismiss = { commandGuideVisible = false },
            connected = model.status == "CONNECTED",
            onRunExample = { command ->
                model.send((command + "\n").toByteArray(Charsets.UTF_8))
                selectedTab = 0
                commandGuideVisible = false
            }
        )
    }


    if (autopilotVisible) {
        AutopilotControlSheet(onDismiss = { autopilotVisible = false })
    }
}

@Composable
private fun TerminalPanel(model: TermuxTerminalViewModel, terminalAreaModifier: Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("LIVE TERMINAL", color = Green, fontSize = 10.sp, letterSpacing = 1.4.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Text("Type a command in the console below. Your shell runs locally on this device.",
            color = Muted, fontSize = 11.sp)
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        StatusChip("DEVICE", "ANDROID")
        StatusChip("SESSION", "LOCAL")
        StatusChip("SHELL", model.status)
    }
    if (model.status == "EXITED" || model.status == "START FAILED") {
        OutlinedButton(
            onClick = model::restartSession,
            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
        ) {
            Text("RESTART LOCAL SHELL", color = Green, letterSpacing = 0.6.sp)
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("DISPLAY SIZE", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = model::decreaseFontSize, modifier = Modifier.heightIn(min = 44.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) { Text("A−", color = Green, fontSize = 16.sp) }
        Text("${model.fontSize} dp", color = Color.White, fontSize = 12.sp)
        OutlinedButton(onClick = model::increaseFontSize, modifier = Modifier.heightIn(min = 44.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) { Text("A+", color = Green, fontSize = 16.sp) }
        TextButton(onClick = model::resetFontSize, modifier = Modifier.heightIn(min = 44.dp)) { Text("RESET", color = Muted, fontSize = 10.sp) }
    }
    Surface(color = Color(0xFF05070B), shape = RoundedCornerShape(16.dp),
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
    Text("ANDROID LOCAL SHELL  •  NO ROOT ACCESS  •  YOUR SESSION STAYS ON THIS DEVICE", color = Muted, fontSize = 9.sp)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgentBottomSheet(onDismiss: () -> Unit, connected: Boolean, onRunExample: (String) -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    var agentMode by rememberSaveable { mutableStateOf("Coach") }
    var selectedTip by remember { mutableStateOf<MentorTip?>(mentorTips.first()) }
    var category by rememberSaveable { mutableStateOf("All") }
    var selected by remember { mutableStateOf<AgentExample?>(null) }
    val categories = listOf("All", "Basics", "Navigation", "Files", "System", "Storage")
    val filtered = agentExamples.filter { example ->
        (category == "All" || example.category == category) &&
            (search.isBlank() || example.title.contains(search, true) ||
                example.command.contains(search, true) || example.explanation.contains(search, true))
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Panel, contentColor = Color.White) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("ANIRUDH COMMAND GUIDE", color = Green, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Text("Find the right command. Understand it before you run it.", style = MaterialTheme.typography.headlineSmall)
            Text("Offline guidance • No account • No root • Approval before command execution",
                color = Muted, style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Coach", "Troubleshoot").forEach { mode ->
                    FilterChip(selected = agentMode == mode, onClick = { agentMode = mode },
                        label = { Text(mode) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Green,
                            selectedLabelColor = Color(0xFF17130B)))
                }
            }
            if (agentMode == "Coach") {
            Text("Search the reviewed command library. Select a guide to see its purpose and exact command before approving it.",
                color = Color(0xFFE1E5EC), style = MaterialTheme.typography.bodyMedium)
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
                            selectedLabelColor = Color(0xFF17130B)))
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
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202938))) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("REVIEW BEFORE EXECUTION", color = Green, fontSize = 10.sp)
                        Text(example.title, style = MaterialTheme.typography.titleMedium)
                        Text(example.command, color = Green, style = MaterialTheme.typography.bodyLarge)
                        Text(example.explanation, color = Color(0xFFE1E5EC), style = MaterialTheme.typography.bodyMedium)
                        Text(example.caution, color = Muted, fontSize = 11.sp)
                        Button(onClick = { onRunExample(example.command) }, enabled = connected,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color(0xFF17130B))) {
                            Text(if (connected) "APPROVE AND RUN THIS COMMAND" else "TERMINAL NOT CONNECTED")
                        }
                    }
                }
            }
            Text("Trust boundary: search only filters this reviewed library. Arbitrary text is never passed to the shell. The agent cannot read other apps' private data or elevate privileges.",
                color = Muted, fontSize = 11.sp)
            } else {
                Text("COMMON TERMINAL PROBLEMS", color = Green, fontSize = 10.sp, letterSpacing = 1.sp)
                Text("Choose a problem. The separate Mentor Output panel below gives a real-world example and a practical fix.",
                    color = Color(0xFFE1E5EC), style = MaterialTheme.typography.bodySmall)
                val areas = listOf("Syntax & Usability", "Environment & Shells", "Safety & Blind Execution", "Performance & Workflow")
                areas.forEach { area ->
                    Text(area, color = Green, style = MaterialTheme.typography.titleSmall)
                    mentorTips.filter { it.area == area }.forEach { tip ->
                        OutlinedButton(onClick = { selectedTip = tip }, modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) {
                            Text(tip.problem, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                selectedTip?.let { tip ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202938))) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("MENTOR OUTPUT PANEL", color = Green, fontSize = 10.sp, letterSpacing = 1.sp)
                            Text(tip.problem, color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Text("REAL-WORLD EXAMPLE", color = Green, fontSize = 10.sp)
                            Text(tip.example, color = Color(0xFFF4F0E8), style = MaterialTheme.typography.bodyMedium)
                            Text("WHY IT HAPPENS", color = Green, fontSize = 10.sp)
                            Text(tip.explanation, color = Color(0xFFE1E5EC), style = MaterialTheme.typography.bodySmall)
                            Text("QUICK FIX", color = Green, fontSize = 10.sp)
                            Text(tip.fix, color = Color(0xFFE1E5EC), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151B26))) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("THE 5 GOLDEN RULES", color = Green, fontSize = 11.sp, letterSpacing = 1.sp)
                        listOf(
                            "1. Know which shell and operating system you are using.",
                            "2. Read the command, check the path and understand the options.",
                            "3. Never run unknown scripts or paste commands blindly.",
                            "4. Avoid admin/root privileges unless truly required.",
                            "5. Back up important data, verify targets and stop runaway work early."
                        ).forEach { Text("✓  $it", color = Color(0xFFE1E5EC), style = MaterialTheme.typography.bodySmall) }
                    }
                }
                Text("Shell note: examples compare Windows PowerShell/CMD, macOS Zsh and Linux Bash. The app's own shell is Android /system/bin/sh, so commands and paths can differ.",
                    color = Muted, fontSize = 11.sp)
            }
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
