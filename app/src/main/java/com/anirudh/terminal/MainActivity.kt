package com.anirudh.terminal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date

private val Background = Color(0xFF080D16)
private val Panel = Color(0xFF101A29)
private val Green = Color(0xFF65E6A5)
private val Muted = Color(0xFF91A3B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { TerminalHome() } }
    }
}

private data class TerminalLine(val text: String, val isCommand: Boolean = false)

@Composable
private fun TerminalHome() {
    var command by remember { mutableStateOf("") }
    var history by remember {
        mutableStateOf(listOf(
            TerminalLine("ANIRUDH TERMINAL  •  Android prototype"),
            TerminalLine("This build uses a safe demo command interpreter, not a system shell."),
            TerminalLine("Type 'help' to see available commands.")
        ))
    }

    fun execute(raw: String) {
        val input = raw.trim()
        if (input.isEmpty()) return
        val output = when {
            input == "help" -> listOf("Available: help, clear, pwd, ls, whoami, uname, date, echo <text>, history", "Commands are simulated. Arbitrary OS commands are disabled.")
            input == "pwd" -> listOf("/data/user/0/com.anirudh.terminal/files")
            input == "ls" -> listOf("Documents/   Downloads/   projects/   .config/")
            input == "whoami" -> listOf("anirudh")
            input == "uname" || input == "uname -a" -> listOf("Android userspace • ARM64 (prototype)")
            input == "date" -> listOf(DateFormat.getDateTimeInstance().format(Date()))
            input == "history" -> history.filter { it.isCommand }.map { it.text }
            input == "clear" -> emptyList()
            input.startsWith("echo ") -> listOf(input.removePrefix("echo "))
            else -> listOf("Command not available in prototype: $input", "A real PTY-backed shell is a later engineering milestone.")
        }
        history = if (input == "clear") emptyList() else history + TerminalLine("\$ $input", true) + output.map { TerminalLine(it) }
    }

    Column(Modifier.fillMaxSize().background(Background).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("ANIRUDH", color = Color.White, fontSize = 22.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Text("TERMINAL", color = Green, fontSize = 12.sp, letterSpacing = 3.sp)
            }
            Surface(color = Panel, shape = RoundedCornerShape(50)) {
                Text(" PREVIEW 0.1.0 ", color = Green, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusChip("ANDROID", "ARM64")
            StatusChip("SESSION", "LOCAL")
            StatusChip("SHELL", "DEMO")
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(history) { line ->
                    Text(line.text, color = if (line.isCommand) Green else Color(0xFFD5DFEA), fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("$", color = Green, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = command, onValueChange = { command = it }, modifier = Modifier.weight(1f), singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 14.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { execute(command); command = "" }),
                    decorationBox = { inner -> Box { if (command.isEmpty()) Text("Enter a demo command…", color = Muted, fontSize = 13.sp); inner() } }
                )
                TextButton(onClick = { execute(command); command = "" }) { Text("RUN", color = Green) }
            }
        }
        Text("Built by Sriramoju Anirudh • Safe prototype; no arbitrary command execution", color = Muted, fontSize = 10.sp)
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
