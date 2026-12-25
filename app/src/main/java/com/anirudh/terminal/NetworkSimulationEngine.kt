package com.anirudh.terminal

import kotlin.math.roundToInt

internal enum class NetworkScenario(
    val label: String,
    val latencyMs: Int,
    val packetLossPercent: Int,
    val bandwidthKbps: Int
) {
    STABLE("Stable Wi-Fi", 35, 0, 24000),
    MOBILE("Mobile network", 115, 2, 8500),
    UNSTABLE("Unstable network", 420, 12, 900)
}

internal data class NetworkSimulationResult(
    val scenario: NetworkScenario,
    val packetsSent: Int,
    val packetsReceived: Int,
    val packetsLost: Int,
    val estimatedLatencyMs: Int,
    val estimatedJitterMs: Int,
    val estimatedBandwidthKbps: Int
)

internal object NetworkSimulationEngine {
    /**
     * Deterministic teaching simulation. It performs no socket operations and sends
     * no packets. Results are estimates derived from the selected scenario profile.
     */
    fun simulate(scenario: NetworkScenario, packetCount: Int = 40): NetworkSimulationResult {
        require(packetCount in 1..500) { "Packet count must be between 1 and 500." }
        val lost = (packetCount * scenario.packetLossPercent / 100.0).roundToInt()
            .coerceIn(0, packetCount)
        return NetworkSimulationResult(
            scenario = scenario,
            packetsSent = packetCount,
            packetsReceived = packetCount - lost,
            packetsLost = lost,
            estimatedLatencyMs = scenario.latencyMs,
            estimatedJitterMs = (scenario.latencyMs * 0.18).roundToInt().coerceAtLeast(1),
            estimatedBandwidthKbps = scenario.bandwidthKbps
        )
    }
}
