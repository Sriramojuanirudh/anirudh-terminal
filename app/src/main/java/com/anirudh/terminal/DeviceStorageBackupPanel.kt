package com.anirudh.terminal

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import java.io.IOException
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
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.viewmodel.compose.viewModel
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
    val terminalModel: TermuxTerminalViewModel = viewModel()
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    var folderName by remember { mutableStateOf<String?>(null) }
    var status by rememberSaveable { mutableStateOf("Choose a folder for portable backups on this phone.") }
    var stagedRestoreId by rememberSaveable { mutableStateOf<String?>(null) }
    var stagedRestoreSummary by rememberSaveable { mutableStateOf<String?>(null) }
    var showRestoreConfirmation by rememberSaveable { mutableStateOf(false) }
    var isApplyingRestore by rememberSaveable { mutableStateOf(false) }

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
                        status = "Restore preparation complete. Review the staged summary, then explicitly confirm to apply it."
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
                    enabled = !isApplyingRestore,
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
                    enabled = folderName != null && !isApplyingRestore,
                    modifier = Modifier.weight(1f)
                ) { Text("BACK UP NOW") }
            }
            OutlinedButton(
                onClick = { backupPicker.launch(arrayOf("application/zip", "application/octet-stream")) },
                enabled = !isApplyingRestore,
                modifier = Modifier.fillMaxWidth()
            ) { Text("VERIFY EXISTING BACKUP") }
            OutlinedButton(
                onClick = { restorePicker.launch(arrayOf("application/zip", "application/octet-stream")) },
                enabled = stagedRestoreId == null && !isApplyingRestore,
                modifier = Modifier.fillMaxWidth()
            ) { Text("PREPARE RESTORE (SAFE STAGING)") }
            stagedRestoreSummary?.let { Text(it, color = StorageGold, fontSize = 10.sp) }
            stagedRestoreId?.let { stageId ->
                Button(
                    onClick = { showRestoreConfirmation = true },
                    enabled = !isApplyingRestore,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("APPLY VERIFIED RESTORE") }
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
                    enabled = !isApplyingRestore,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("DISCARD STAGED RESTORE") }
            }
            Text(status, color = StorageMuted, fontSize = 10.sp)
        }
        if (showRestoreConfirmation) {
            AlertDialog(
                onDismissRequest = { if (!isApplyingRestore) showRestoreConfirmation = false },
                title = { Text("Apply verified restore?") },
                text = {
                    Text(
                        "This replaces the Projects folder and any included terminal configuration. " +
                            "Included learning data is restored to matching local profiles. If the backup " +
                            "contains one profile with a different ID, its progress is mapped to your current " +
                            "active profile; multi-profile backups require matching local profile IDs. " +
                            "A rollback copy is kept before changes. The encrypted profile registry, " +
                            "Android Keystore keys and command history are not restored. Backup ZIP files " +
                            "are not encrypted."
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = !isApplyingRestore,
                        onClick = {
                            val selectedStageId = stagedRestoreId ?: return@TextButton
                            showRestoreConfirmation = false
                            isApplyingRestore = true
                            status = "Stopping the local shell and applying the verified restore…"
                            terminalModel.beginRestore()
                            scope.launch {
                                val outcome = runCatching {
                                    withContext(Dispatchers.IO) {
                                        if (!terminalModel.awaitRestoreStop()) {
                                            throw IOException(
                                                "Terminal session did not stop within five seconds. " +
                                                    "Restore was cancelled; close and reopen the app."
                                            )
                                        }
                                        manager.applyRestore(selectedStageId)
                                    }
                                }
                                outcome.onSuccess { result ->
                                    stagedRestoreId = null
                                    stagedRestoreSummary = null
                                    status = "Restore complete: " + result.filesChanged +
                                        " file targets and " + result.preferencesChanged +
                                        " preference sets applied."
                                    terminalModel.finishRestore()
                                    isApplyingRestore = false
                                    activity?.recreate()
                                }.onFailure { error ->
                                    val message = error.message ?: "Restore could not be completed."
                                    status = message
                                    val mustClose = message.contains("rollback is pending", ignoreCase = true) ||
                                        message.contains("terminal session did not stop", ignoreCase = true)
                                    isApplyingRestore = false
                                    if (mustClose) {
                                        activity?.finishAffinity()
                                    } else {
                                        terminalModel.finishRestore()
                                        activity?.recreate()
                                    }
                                }
                            }
                        }
                    ) { Text("APPLY RESTORE") }
                },
                dismissButton = {
                    TextButton(
                        enabled = !isApplyingRestore,
                        onClick = { showRestoreConfirmation = false }
                    ) { Text("CANCEL") }
                }
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
