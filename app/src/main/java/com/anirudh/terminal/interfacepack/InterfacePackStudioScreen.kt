package com.anirudh.terminal.interfacepack

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun InterfacePackStudioScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val packsRoot = remember(context) { java.io.File(context.filesDir, "interface-packs") }
    val manager = remember(packsRoot) {
        InterfacePackManager(packsRoot, InterfacePackManifestJson::decode)
    }
    val scope = rememberCoroutineScope()
    var refreshKey by remember { mutableIntStateOf(0) }
    var packs by remember { mutableStateOf(emptyList<InstalledInterfacePack>()) }
    var active by remember { mutableStateOf<ActiveInterfacePack?>(null) }
    var status by remember { mutableStateOf("Import a compatible .zip interface package to get started.") }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(refreshKey) {
        val snapshot = withContext(Dispatchers.IO) {
            manager.installedPacks() to manager.activePack()
        }
        packs = snapshot.first
        active = snapshot.second
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) {
            scope.launch {
                busy = true
                status = "Validating and importing package…"
                val outcome = runCatching {
                    withContext(Dispatchers.IO) {
                        val input = context.contentResolver.openInputStream(uri)
                            ?: throw IllegalStateException("Android could not open the selected ZIP.")
                        input.use {
                            InterfacePackImporter.import(
                                input = it,
                                packsRoot = packsRoot,
                                currentAppVersionCode = context.packageManager.getPackageInfo(context.packageName, 0).versionCode,
                                decodeManifest = InterfacePackManifestJson::decode
                            )
                        }
                    }
                }
                status = outcome.fold(
                    onSuccess = { result ->
                        when (result) {
                            is InterfacePackImportResult.Success ->
                                "Installed ${result.pack.displayName} ${result.pack.version}. Activate it when ready."
                            is InterfacePackImportResult.Failure -> "Import rejected: ${result.reason}"
                        }
                    },
                    onFailure = { "Import failed: ${it.message?.take(140) ?: "unexpected error"}" }
                )
                busy = false
                refreshKey++
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "studio-header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("ANIRUDH INTERFACE STUDIO", style = MaterialTheme.typography.titleLarge, color = Color(0xFFD8B56D))
                Text(
                    "Import and manage versioned 3D asset packages. Packages stay inside app-private storage; ZIP files cannot run scripts or executable code.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = { picker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (busy) "IMPORTING…" else "IMPORT INTERFACE ZIP")
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Text(status, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("INSTALLED PACKAGES", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = { refreshKey++ }, enabled = !busy) { Text("Refresh") }
                }
            }
        }
        if (packs.isEmpty()) {
            item(key = "empty-pack-list") {
                Text("No interface packages installed.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(packs, key = { pack -> "${pack.packId}:${pack.version}" }) { pack ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(pack.displayName, style = MaterialTheme.typography.titleMedium)
                        Text("${pack.packId} • ${pack.version}", style = MaterialTheme.typography.bodySmall)
                        Text("${pack.assetCount} assets • ${pack.totalBytes / (1024 * 1024)} MiB", style = MaterialTheme.typography.bodySmall)
                        if (active == ActiveInterfacePack(pack.packId, pack.version)) {
                            Text("ACTIVE PACKAGE", color = Color(0xFFD8B56D), style = MaterialTheme.typography.labelMedium)
                        } else {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val success = withContext(Dispatchers.IO) {
                                            manager.activate(pack.packId, pack.version)
                                        }
                                        status = if (success) "Activated ${pack.displayName} ${pack.version}." else "Could not activate this package."
                                        refreshKey++
                                    }
                                },
                                enabled = !busy
                            ) { Text("Activate version") }
                        }
                    }
                }
            }
        }
        item(key = "rollback-action") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val success = withContext(Dispatchers.IO) { manager.rollback() }
                            status = if (success) "Restored the previous active package." else "No valid previous package is available."
                            refreshKey++
                        }
                    },
                    enabled = !busy && active != null,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("ROLL BACK TO PREVIOUS INTERFACE") }
                Text(
                    "Current stage: package import, integrity checks, installation and version switching. 3D rendering is not enabled yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
