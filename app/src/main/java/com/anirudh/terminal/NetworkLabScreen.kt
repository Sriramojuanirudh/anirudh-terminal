package com.anirudh.terminal

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import java.net.HttpURLConnection
import java.net.URL

private val LabGold = Color(0xFFD8B56D)
private val LabPanel = Color(0xFF151B26)
private val LabMuted = Color(0xFFA5ADBA)

private data class OnlineConnectivityResult(
    val reachable: Boolean,
    val latencyMs: Long?,
    val message: String,
    val transport: String
)

@Composable
internal fun NetworkLabScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var scenarioName by rememberSaveable { mutableStateOf(NetworkScenario.STABLE.name) }
    var simulation by remember { mutableStateOf<NetworkSimulationResult?>(null) }
    var onlineResult by remember { mutableStateOf<OnlineConnectivityResult?>(null) }
    var checkingOnline by rememberSaveable { mutableStateOf(false) }
    val scenario = NetworkScenario.values().firstOrNull { it.name == scenarioName }
        ?: NetworkScenario.STABLE

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("NETWORK LAB", color = LabGold, fontSize = 11.sp, letterSpacing = 1.5.sp)
        Text("Understand networks by experimenting safely.", color = Color.White,
            style = MaterialTheme.typography.headlineSmall)
        Text(
            "Run a fully local simulation without internet, or explicitly test whether this phone can reach an online endpoint.",
            color = LabMuted, style = MaterialTheme.typography.bodyMedium
        )

        Card(colors = CardDefaults.cardColors(containerColor = LabPanel)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("01 • OFFLINE SIMULATION", color = LabGold, fontSize = 10.sp, letterSpacing = 1.sp)
                Text("Choose a simulated network profile. These are teaching estimates, not measurements of your real connection.",
                    color = Color.White, style = MaterialTheme.typography.bodySmall)
                NetworkScenario.values().forEach { option ->
                    FilterChip(
                        selected = scenario == option,
                        onClick = { scenarioName = option.name; simulation = null },
                        label = { Text("${option.label} • ${option.latencyMs} ms") }
                    )
                }
                Button(
                    onClick = { simulation = NetworkSimulationEngine.simulate(scenario) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("RUN OFFLINE SIMULATION") }

                simulation?.let { result ->
                    Text("SIMULATED RESULT", color = LabGold, fontSize = 10.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Metric("SENT", result.packetsSent.toString())
                        Metric("RECEIVED", result.packetsReceived.toString())
                        Metric("LOST", result.packetsLost.toString())
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Metric("LATENCY", "${result.estimatedLatencyMs} ms")
                        Metric("JITTER", "${result.estimatedJitterMs} ms")
                        Metric("BANDWIDTH", "${result.estimatedBandwidthKbps} kbps")
                    }
                    Text("No network request was made. No packets left this device.",
                        color = LabMuted, fontSize = 11.sp)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = LabPanel)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("02 • ONLINE CONNECTIVITY", color = LabGold, fontSize = 10.sp, letterSpacing = 1.sp)
                Text("This check runs only after you tap the button. It makes one small HTTPS request to Android's connectivity-check endpoint; it does not send your project or profile data.",
                    color = Color.White, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(
                    onClick = {
                        if (!checkingOnline) {
                            checkingOnline = true
                            onlineResult = null
                            scope.launch {
                                onlineResult = withContext(Dispatchers.IO) {
                                    checkConnectivity(context)
                                }
                                checkingOnline = false
                            }
                        }
                    },
                    enabled = !checkingOnline,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (checkingOnline) "CHECKING CONNECTION…" else "CHECK INTERNET CONNECTION") }

                onlineResult?.let { result ->
                    Text(if (result.reachable) "ONLINE • REACHABLE" else "NOT REACHABLE",
                        color = if (result.reachable) LabGold else Color(0xFFF08A86),
                        fontSize = 12.sp)
                    Text(result.message, color = Color.White, fontSize = 12.sp)
                    Text("Network: ${result.transport}" +
                        (result.latencyMs?.let { " • Response: ${it} ms" } ?: ""),
                        color = LabMuted, fontSize = 11.sp)
                }
            }
        }
        Text("Offline simulation works without Wi-Fi or mobile data. Online checks require a working internet connection. Neither mode executes terminal commands.",
            color = LabMuted, fontSize = 10.sp)
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = LabMuted, fontSize = 9.sp)
        Text(value, color = Color.White, fontSize = 13.sp)
    }
}

private fun checkConnectivity(context: Context): OnlineConnectivityResult {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = manager.activeNetwork
        ?: return OnlineConnectivityResult(false, null, "No active network is connected.", "None")
    val capabilities = manager.getNetworkCapabilities(network)
        ?: return OnlineConnectivityResult(false, null, "Network capabilities are unavailable.", "Unknown")
    if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
        return OnlineConnectivityResult(false, null, "The active network does not advertise internet access.", "Local network")
    }
    val transport = when {
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
        else -> "Other"
    }
    var connection: HttpURLConnection? = null
    return try {
        val started = SystemClock.elapsedRealtime()
        connection = (URL("https://connectivitycheck.gstatic.com/generate_204").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 3500
            readTimeout = 3500
            instanceFollowRedirects = false
            useCaches = false
        }
        val code = connection.responseCode
        val elapsed = SystemClock.elapsedRealtime() - started
        OnlineConnectivityResult(
            reachable = code == 204,
            latencyMs = elapsed,
            message = if (code == 204) "The connectivity endpoint responded successfully (HTTP 204)."
                else "The endpoint responded with HTTP $code. A captive portal or network filter may be involved.",
            transport = transport
        )
    } catch (error: Exception) {
        OnlineConnectivityResult(false, null,
            "Could not reach the connectivity endpoint (${error.javaClass.simpleName}).",
            transport)
    } finally {
        connection?.disconnect()
    }
}
