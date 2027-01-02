package com.anirudh.terminal

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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

private val StorageGold = Color(0xFFD8B56D)
private val StoragePanel = Color(0xFF151B26)
private val StorageMuted = Color(0xFFA5ADBA)

@Composable
internal fun DeviceStorageBackupPanel() {
    val context = LocalContext.current
    val manager = remember(context) { StorageBackupManager(context) }
    val scope = rememberCoroutineScope()
    var folderName by remember { mutableStateOf<String?>(null) }
    var status by rememberSaveable { mutableStateOf("Choose a folder for portable backups on this phone.") }

    LaunchedEffect(manager) {
        folderName = withContext(Dispatchers.IO) { manager.folderName() }
    }

    val backupPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                status = "Verifying backup contents and checksums…"
                runCatching { withContext(Dispatchers.IO) { manager.verifyBackup(uri) } }
                    .onSuccess { result ->
                        status = "Verified ${result.verifiedFiles} files (${result.totalBytes} bytes). No data was restored or changed."
                    }
                    .onFailure { status = it.message ?: "Backup verification failed." }
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                manager.rememberFolder(uri)
                folderName = null
                status = "Checking selected folder…"
                scope.launch {
                    val selectedName = withContext(Dispatchers.IO) { manager.folderName() }
                    folderName = selectedName
                    status = if (selectedName != null) "Folder connected. Your data remains on this device."
                        else "The selected folder could not be read."
                }
            }.onFailure {
                status = it.message ?: "Could not connect that folder."
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = StoragePanel),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text("DEVICE STORAGE & BACKUPS", color = StorageGold, fontSize = 10.sp, letterSpacing = 1.2.sp)
            Text(folderName?.let { "Backup folder: $it" } ?: "No shared backup folder selected",
                color = Color.White, fontSize = 12.sp)
            Text("Recommended location: Documents/AnirudhTerminal", color = StorageGold, fontSize = 10.sp)
            Text(
                "Live projects and the terminal continue using the app's private workspace. A backup copies projects, shell configuration and learning progress into your chosen folder.",
                color = StorageMuted, fontSize = 10.sp
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { folderPicker.launch(null) },
                    modifier = Modifier.weight(1f)
                ) { Text(if (folderName == null) "CHOOSE FOLDER" else "CHANGE FOLDER") }
                Button(
                    onClick = {
                        scope.launch {
                            status = "Creating backup on this device…"
                            runCatching { withContext(Dispatchers.IO) { manager.createBackup() } }
                                .onSuccess { status = "Backup saved in $folderName / Backups." }
                                .onFailure { status = it.message ?: "Backup failed." }
                        }
                    },
                    enabled = folderName != null,
                    modifier = Modifier.weight(1f)
                ) { Text("BACK UP NOW") }
            }
            OutlinedButton(
                onClick = { backupPicker.launch(arrayOf("application/zip", "application/octet-stream")) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("VERIFY EXISTING BACKUP") }
            Text(status, color = StorageMuted, fontSize = 10.sp)
        }
    }
}
