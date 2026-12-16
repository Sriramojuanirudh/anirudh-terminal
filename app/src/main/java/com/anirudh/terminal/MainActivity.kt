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
import androidx.compose.runtime.Composable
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { TerminalHome() } }
    }
}

@Composable
private fun TerminalHome(model: TermuxTerminalViewModel = viewModel()) {
    Column(
        Modifier.fillMaxSize().background(Background).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(model.title, color = Color.White, fontSize = 20.sp)
                Text("ANIRUDH TERMINAL", color = Green, fontSize = 10.sp, letterSpacing = 2.sp)
            }
            Surface(color = Panel, shape = RoundedCornerShape(50)) {
                Text(" VT ENGINE ", color = Green, fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
            }
        }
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
            modifier = Modifier.weight(1f).fillMaxWidth()) {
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
        Text("Pinch to zoom • Local /system/bin/sh • No root access", color = Muted, fontSize = 10.sp)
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
