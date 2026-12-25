package com.anirudh.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ProfileGate(content: @Composable (LocalUserProfile) -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { LocalProfileStore(context) }
    var profile by remember { mutableStateOf<LocalUserProfile?>(null) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }

    LaunchedEffect(store, retry) {
        loading = true
        loadError = null
        val result = withContext(Dispatchers.IO) {
            runCatching { store.activeProfile() }
        }
        result.onSuccess { profile = it }
            .onFailure { loadError = it.message ?: "Could not open the local profile vault." }
        loading = false
    }

    when {
        loading -> Box(
            modifier = Modifier.fillMaxSize().background(Color(0xFF090B10)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("ANIRUDH TERMINAL", color = Color(0xFFD8B56D), fontSize = 13.sp, letterSpacing = 1.5.sp)
                Text("Opening your private workspace…", color = Color(0xFFC8CFD9), fontSize = 12.sp)
            }
        }
        loadError != null -> Box(
            modifier = Modifier.fillMaxSize().background(Color(0xFF090B10)).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(color = Color(0xFF151B26), shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("PROFILE VAULT NOT AVAILABLE", color = Color(0xFFD8B56D), fontSize = 12.sp)
                    Text(loadError.orEmpty(), color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodyMedium)
                    Text("Your existing profile data has not been reset. Retry to attempt opening it again.",
                        color = Color(0xFFA5ADBA), style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { retry++ }, modifier = Modifier.fillMaxWidth()) {
                        Text("RETRY")
                    }
                }
            }
        }
        profile == null -> ProfileSetupScreen(store = store, onCreated = { profile = it })
        else -> content(profile!!)
    }
}

@Composable
private fun ProfileSetupScreen(
    store: LocalProfileStore,
    onCreated: (LocalUserProfile) -> Unit
) {
    var username by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var suggestion by rememberSaveable { mutableStateOf<String?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF090B10)).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF151B26),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("ANIRUDH TERMINAL", color = Color(0xFFD8B56D), fontSize = 12.sp, letterSpacing = 1.5.sp)
                Text("Set up your workspace", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Create a private profile for this device. Your workspace opens here next time, with your learning progress kept locally.",
                    color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        message = null
                        suggestion = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Username") },
                    placeholder = { Text("e.g. anirudh_dev") },
                    supportingText = { Text("3–20 characters. Letters, numbers and underscores.") }
                )
                if (message != null) {
                    Text(message!!, color = Color(0xFFFFC078), style = MaterialTheme.typography.bodySmall)
                }
                if (suggestion != null) {
                    Text("Suggested available name: $suggestion", color = Color(0xFFD8B56D), fontWeight = FontWeight.SemiBold)
                    TextButton(
                        onClick = {
                            username = suggestion.orEmpty()
                            message = null
                            suggestion = null
                        }
                    ) { Text("USE SUGGESTED USERNAME", color = Color(0xFFD8B56D)) }
                }
                Button(
                    onClick = {
                        if (!creating) {
                            creating = true
                            message = null
                            scope.launch {
                                try {
                                    when (val result = withContext(Dispatchers.IO) { store.createProfile(username) }) {
                                        is ProfileCreationResult.Created -> onCreated(result.profile)
                                        is ProfileCreationResult.NameTaken -> {
                                            suggestion = result.suggestedUsername
                                            message = "That username is already used on this device."
                                        }
                                        is ProfileCreationResult.Invalid -> {
                                            message = result.reason
                                            suggestion = null
                                        }
                                    }
                                } catch (error: Exception) {
                                    message = error.message ?: "Could not create the local profile."
                                } finally {
                                    creating = false
                                }
                            }
                        }
                    },
                    enabled = !creating,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD8B56D),
                        contentColor = Color(0xFF17130B)
                    )
                ) {
                    Text(if (creating) "CREATING WORKSPACE…" else "CREATE MY WORKSPACE", fontWeight = FontWeight.Bold)
                }
                Text(
                    "Privacy: the profile registry is encrypted with an Android Keystore key. This first setup does not request access to contacts, photos, messages or other apps.",
                    color = Color(0xFFA5ADBA), style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Username availability is checked only against profiles on this phone until the optional online identity service is configured.",
                    color = Color(0xFFA5ADBA), style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
