package com.anirudh.terminal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.nio.charset.StandardCharsets

private val Background = Color(0xFF080D16)
private val Panel = Color(0xFF101A29)
private val Green = Color(0xFF65E6A5)
private val Muted = Color(0xFF91A3B8)
private val TextColor = Color(0xFFD5DFEA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { TerminalHome() } }
    }
}

@Composable
private fun TerminalHome() {
    var command by remember { mutableStateOf("") }
    var terminalText by remember {
        mutableStateOf("ANIRUDH TERMINAL  •  Native PTY preview\r\nStarting local Android shell…\r\n")
    }
    var shellStatus by remember { mutableStateOf("STARTING") }
    var session by remember { mutableStateOf<PtySession?>(null) }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        try {
            val opened = withContext(Dispatchers.IO) { PtySession.open() }
            session = opened
            shellStatus = "CONNECTED"
        } catch (error: Exception) {
            shellStatus = "FAILED"
            terminalText += "\r\n[Unable to start local shell: ${error.message}]\r\n"
        }
    }

    LaunchedEffect(session) {
        val active = session ?: return@LaunchedEffect
        val buffer = ByteArray(8192)
        val decoder = Utf8StreamDecoder()
        while (isActive) {
            try {
                val count = withContext(Dispatchers.IO) { active.read(buffer, 250) }
                if (count > 0) {
                    val chunk = decoder.decode(buffer, count)
                    if (chunk.isNotEmpty()) terminalText = (terminalText + chunk).takeLast(80000)
                }
            } catch (error: IOException) {
                shellStatus = "SHELL EXITED"
                session = null
                terminalText += decoder.finish()
                terminalText += "\r\n[Shell session ended: ${error.message}]\r\n"
                break
            } catch (error: Exception) {
                shellStatus = "ERROR"
                session = null
                terminalText += runCatching { decoder.finish() }.getOrDefault("")
                terminalText += "\r\n[Terminal read error: ${error.message}]\r\n"
                break
            }
        }
    }

    DisposableEffect(session) {
        val active = session
        onDispose {
            if (active != null) {
                Thread({ runCatching { active.close() } }, "anirudh-pty-close").start()
            }
        }
    }

    LaunchedEffect(terminalText) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    fun writeToShell(value: String) {
        val active = session ?: return
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    active.write(value.toByteArray(StandardCharsets.UTF_8))
                }
            } catch (error: Exception) {
                shellStatus = "WRITE ERROR"
                terminalText += "\r\n[Input error: ${error.message}]\r\n"
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(Background).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("ANIRUDH", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("TERMINAL", color = Green, fontSize = 12.sp, letterSpacing = 3.sp)
            }
            Surface(color = Panel, shape = RoundedCornerShape(50)) {
                Text(" PTY PREVIEW 0.2.0 ", color = Green, fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusChip("DEVICE", "ANDROID")
            StatusChip("SESSION", if (session == null) "LOCAL" else "PTY")
            StatusChip("SHELL", shellStatus)
        }

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            // Estimate terminal cells from the monospace font and available content area.
            val terminalColumns = ((maxWidth - 28.dp) / 7.2.dp).toInt().coerceIn(20, 240)
            val terminalRows = ((maxHeight - 28.dp) / 18.dp).toInt().coerceIn(5, 120)

            LaunchedEffect(session, terminalRows, terminalColumns) {
                val active = session ?: return@LaunchedEffect
                runCatching {
                    withContext(Dispatchers.IO) {
                        active.resize(terminalRows, terminalColumns)
                    }
                }.onFailure {
                    terminalText += "\\r\\n[Terminal resize failed: ${it.message}]\\r\\n"
                }
            }

            Surface(
                color = Panel,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = terminalText,
                    color = TextColor,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(14.dp)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val active = session
                    if (active != null) scope.launch {
                        runCatching { withContext(Dispatchers.IO) { active.interrupt() } }
                            .onFailure { terminalText += "\r\n[Ctrl+C failed: ${it.message}]\r\n" }
                    }
                },
                enabled = session != null
            ) { Text("CTRL+C", color = Green) }

            OutlinedButton(onClick = { terminalText = "" }) {
                Text("CLEAR VIEW", color = Muted)
            }
        }

        Surface(color = Panel, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("$", color = Green, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = command,
                    onValueChange = { command = it },
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    singleLine = true,
                    enabled = session != null,
                    textStyle = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 14.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        val submitted = command
                        command = ""
                        writeToShell("$submitted\n")
                    }),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (command.isEmpty()) Text("Type a shell command…", color = Muted, fontSize = 13.sp)
                            inner()
                        }
                    }
                )
                TextButton(
                    onClick = {
                        val submitted = command
                        command = ""
                        writeToShell("$submitted\n")
                    },
                    enabled = session != null
                ) { Text("SEND", color = Green) }
            }
        }
        Text(
            "Local /system/bin/sh • Runs as the app user • No root access",
            color = Muted,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun StatusChip(label: String, value: String) {
    Surface(color = Panel, shape = RoundedCornerShape(8.dp)) {
        Row(
            Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(label, color = Muted, fontSize = 9.sp)
            Text(value, color = Green, fontSize = 9.sp)
        }
    }
}
