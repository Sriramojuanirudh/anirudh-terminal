package com.anirudh.terminal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class TerminalLesson(
    val id: String,
    val level: String,
    val title: String,
    val explanation: String,
    val example: String,
    val practice: String
)

private val lessons = listOf(
    TerminalLesson("01", "START HERE", "What is a terminal?",
        "A terminal is a text-based way to talk to your device. You type a command, the shell reads it, and the device shows a result. It is not magic and it does not automatically give you administrator powers.",
        "echo Hello, world!", "Run the example and change the words after echo."),
    TerminalLesson("02", "START HERE", "Meet the shell",
        "A shell is the program that understands commands. This app starts Android's local /system/bin/sh. Android is not a full desktop Linux distribution, so some Linux commands and packages may be missing.",
        "whoami", "Run whoami and read the account name it prints."),
    TerminalLesson("03", "BEGINNER", "Where am I? Moving around",
        "Folders are places that contain files and other folders. pwd prints your current folder. ls lists its contents. cd changes the current folder.",
        "pwd\nls\ncd ..\npwd", "Run pwd, then ls. Notice how the current location is shown."),
    TerminalLesson("04", "BEGINNER", "Files and folders",
        "A file stores information. A folder groups files. Start by listing items and reading help before changing or deleting anything.",
        "ls -la\ncat /system/build.prop", "Try ls -la. Do not delete or overwrite files while learning."),
    TerminalLesson("05", "FOUNDATION", "Commands, options and help",
        "Many commands accept options that change their behavior. A space separates the command from its options and arguments. Read a command's help or manual before using unfamiliar options.",
        "echo Terminal practice\nuname -a\ndate", "Run each line separately and describe what changed."),
    TerminalLesson("06", "INTERMEDIATE", "Permissions and safety",
        "Permissions control who can read, write or run a file. Android apps run inside separate sandboxes. This terminal does not have root access, and you should never paste a command you do not understand.",
        "id\nls -l", "Compare the permission letters shown by ls -l. Do not try root commands."),
    TerminalLesson("07", "INTERMEDIATE", "Scripts and automation",
        "A shell script is a text file containing commands. Scripts can automate repeated work. Learn to read every line first, and only run scripts from sources you trust.",
        "echo 'first script idea' ", "Explain what the echo command does before trying to build a script."),
    TerminalLesson("08", "ADVANCED PATH", "Git and developer workflows",
        "Git records changes to project files so you can review and recover work. A full Git workflow needs Git installed in a supported environment. This Android system shell may not include it by default.",
        "git --version", "Check whether Git is available. If the command is missing, that is an environment limitation, not a mistake.")
)

@Composable
internal fun TerminalLearningScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("terminal_learning", android.content.Context.MODE_PRIVATE) }
    val completed = remember {
        mutableStateListOf<String>().apply {
            addAll(prefs.getStringSet("completed_lessons", emptySet()) ?: emptySet())
        }
    }
    val progress = completed.size.toFloat() / lessons.size.toFloat()

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("TERMINAL LEARNING PATH", color = Color(0xFF65E6A5), fontSize = 11.sp, letterSpacing = 1.5.sp)
        Text("Start from zero. Build real skills.", style = MaterialTheme.typography.headlineSmall, color = Color.White)
        Text("Short lessons, safe examples and practice tasks. You do not need previous programming experience.",
            color = Color(0xFFB6C4D5), style = MaterialTheme.typography.bodyMedium)
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF101A29))) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${completed.size} of ${lessons.size} lessons completed", color = Color.White)
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF65E6A5), trackColor = Color(0xFF26364A))
            }
        }
        lessons.forEach { lesson ->
            val isDone = lesson.id in completed
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF101A29))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("LESSON ${lesson.id} • ${lesson.level}", color = Color(0xFF65E6A5), fontSize = 10.sp)
                        Text(if (isDone) "COMPLETED ✓" else "NOT STARTED", color = Color(0xFFB6C4D5), fontSize = 10.sp)
                    }
                    Text(lesson.title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text(lesson.explanation, color = Color(0xFFB6C4D5), style = MaterialTheme.typography.bodyMedium)
                    Text("EXAMPLE", color = Color(0xFF65E6A5), fontSize = 10.sp)
                    Text(lesson.example, color = Color(0xFFE5EDF7), fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().padding(10.dp))
                    Text("YOUR PRACTICE", color = Color(0xFF65E6A5), fontSize = 10.sp)
                    Text(lesson.practice, color = Color(0xFFB6C4D5), style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = {
                        if (isDone) completed.remove(lesson.id) else completed.add(lesson.id)
                        prefs.edit().putStringSet("completed_lessons", completed.toSet()).apply()
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (isDone) "MARK AS NOT DONE" else "MARK LESSON COMPLETE")
                    }
                }
            }
        }
        Text("Learning note: examples are intentionally conservative. Android's built-in shell is not the same as a full Linux distribution.",
            color = Color(0xFF91A3B8), fontSize = 11.sp)
    }
}
