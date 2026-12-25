package com.anirudh.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkSimulationEngineTest {
    @Test
    fun stableProfileReceivesEveryPacket() {
        val result = NetworkSimulationEngine.simulate(NetworkScenario.STABLE, 40)
        assertEquals(40, result.packetsSent)
        assertEquals(40, result.packetsReceived)
        assertEquals(0, result.packetsLost)
        assertEquals(35, result.estimatedLatencyMs)
    }

    @Test
    fun mobileProfileCalculatesPacketLossDeterministically() {
        val result = NetworkSimulationEngine.simulate(NetworkScenario.MOBILE, 40)
        assertEquals(1, result.packetsLost)
        assertEquals(39, result.packetsReceived)
        assertEquals(40, result.packetsReceived + result.packetsLost)
    }

    @Test
    fun unstableProfileShowsHigherLatencyAndLoss() {
        val stable = NetworkSimulationEngine.simulate(NetworkScenario.STABLE)
        val unstable = NetworkSimulationEngine.simulate(NetworkScenario.UNSTABLE)
        assertTrue(unstable.estimatedLatencyMs > stable.estimatedLatencyMs)
        assertTrue(unstable.packetsLost > stable.packetsLost)
    }

    @Test(expected = IllegalArgumentException::class)
    fun packetCountMustBeBounded() {
        NetworkSimulationEngine.simulate(NetworkScenario.STABLE, 501)
    }
}
