package com.anirudh.terminal

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
    var stagedRestoreId by rememberSaveable { mutableStateOf<String?>(null) }
    var stagedRestoreSummary by rememberSaveable { mutableStateOf<String?>(null) }
    var showRestoreConfirmation by rememberSaveable { mutableStateOf(false) }
    var isRestoring by rememberSaveable { mutableStateOf(false) }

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

    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                status = "Validating and staging backup privately…"
                runCatching { withContext(Dispatchers.IO) { manager.prepareRestore(uri) } }
                    .onSuccess { stage ->
                        stagedRestoreId = stage.id
                        stagedRestoreSummary = "Prepared ${stage.verifiedFiles} files (${stage.totalBytes} bytes). Existing app data has not changed."
                        status = "Backup verified and staged privately. No live app data has changed."
                    }
                    .onFailure { status = it.message ?: "Could not prepare this backup." }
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
            OutlinedButton(
                onClick = { restorePicker.launch(arrayOf("application/zip", "application/octet-stream")) },
                enabled = stagedRestoreId == null,
                modifier = Modifier.fillMaxWidth()
            ) { Text("PREPARE RESTORE (SAFE STAGING)") }
            stagedRestoreSummary?.let { Text(it, color = StorageGold, fontSize = 10.sp) }
            stagedRestoreId?.let { stageId ->
                OutlinedButton(
                    onClick = { showRestoreConfirmation = true },
                    enabled = !isRestoring,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (isRestoring) "RESTORE IN PROGRESS…" else "APPLY RESTORE") }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            runCatching { withContext(Dispatchers.IO) { manager.discardRestoreStage(stageId) } }
                                .onSuccess {
                                    stagedRestoreId = null
                                    stagedRestoreSummary = null
                                    status = "Staged restore discarded. Existing app data remains unchanged."
                                }
                                .onFailure { status = it.message ?: "Could not discard staged restore." }
                        }
                    },
                    enabled = !isRestoring,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("DISCARD STAGED RESTORE") }
            }
            Text(status, color = StorageMuted, fontSize = 10.sp)
        }
    }

    if (showRestoreConfirmation) {
        AlertDialog(
            onDismissRequest = { if (!isRestoring) showRestoreConfirmation = false },
            title = { Text("Apply this backup?") },
            text = {
                Text(
                    "The Projects workspace and any included terminal configuration paths (such as bin, .config and .local) are replaced with the backup contents. " +
                        "Newer files inside those replaced directories may be removed. Learning preference files included in the backup are restored; preference files absent from it remain unchanged. " +
                        "Existing data is snapshotted for rollback. The encrypted profile registry and Android Keystore keys are not included. The app reloads after a successful restore."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirmation = false
                        scope.launch {
                            isRestoring = true
                            val result = runCatching {
                                withContext(Dispatchers.IO) { manager.applyRestore(stageId = stagedRestoreId ?: return@withContext null) }
                            }
                            result.onSuccess { restored ->
                                if (restored != null) {
                                    stagedRestoreId = null
                                    stagedRestoreSummary = null
                                    status = "Restored ${restored.filesChanged} file groups and ${restored.preferencesChanged} learning preference sets. Reloading…"
                                    (context as? Activity)?.recreate()
                                }
                            }.onFailure { error ->
                                status = error.message ?: "Restore failed. Previous data has been preserved."
                                if (error.message?.contains("rollback is pending", ignoreCase = true) == true) {
                                    (context.applicationContext as? AnirudhTerminalApplication)
                                        ?.requireRecovery(error.message ?: "Restore rollback is pending.")
                                    (context as? Activity)?.recreate()
                                }
                            }
                            isRestoring = false
                        }
                    },
                    enabled = !isRestoring
                ) { Text("RESTORE DATA") }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showRestoreConfirmation = false },
                    enabled = !isRestoring
                ) { Text("CANCEL") }
            }
        )
    }

}
