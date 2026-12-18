package com.anirudh.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentAiDevicePolicyTest {
    private fun device(
        totalRamGb: Int = 8,
        availableRamGb: Int = 3,
        freeStorageGb: Int = 10,
        lowRam: Boolean = false
    ) = StudentAiDeviceSnapshot(
        totalRamBytes = totalRamGb.toLong() * 1024 * 1024 * 1024,
        availableRamBytes = availableRamGb.toLong() * 1024 * 1024 * 1024,
        availableStorageBytes = freeStorageGb.toLong() * 1024 * 1024 * 1024,
        isLowRamDevice = lowRam
    )

    @Test
    fun acceptsDeviceMeetingConservativeRequirements() {
        assertEquals(StudentAiReadiness.READY, StudentAiDevicePolicy.evaluate(device()))
        assertTrue(StudentAiDevicePolicy.isRecommended(device()))
    }

    @Test
    fun rejectsLowRamClassDevicesBeforeOtherChecks() {
        assertEquals(
            StudentAiReadiness.LOW_RAM_DEVICE,
            StudentAiDevicePolicy.evaluate(device(lowRam = true, totalRamGb = 12))
        )
    }

    @Test
    fun rejectsInsufficientPhysicalMemory() {
        assertEquals(
            StudentAiReadiness.LOW_MEMORY,
            StudentAiDevicePolicy.evaluate(device(totalRamGb = 4, availableRamGb = 3))
        )
    }

    @Test
    fun rejectsInsufficientCurrentlyAvailableMemory() {
        assertEquals(
            StudentAiReadiness.LOW_MEMORY,
            StudentAiDevicePolicy.evaluate(device(totalRamGb = 8, availableRamGb = 1))
        )
    }

    @Test
    fun rejectsInsufficientStorage() {
        assertEquals(
            StudentAiReadiness.LOW_STORAGE,
            StudentAiDevicePolicy.evaluate(device(freeStorageGb = 1))
        )
    }

    @Test
    fun capableButNotRecommendedDeviceIsNotMislabelledAsRecommended() {
        assertEquals(StudentAiReadiness.READY, StudentAiDevicePolicy.evaluate(device(totalRamGb = 6)))
        assertFalse(StudentAiDevicePolicy.isRecommended(device(totalRamGb = 6)))
    }

    @Test
    fun catalogPinsModelIntegrityAndRuntime() {
        assertEquals(64, StudentAiModelCatalog.MODEL_SHA256.length)
        assertTrue(StudentAiModelCatalog.MODEL_URL.startsWith("https://"))
        assertEquals("llama.cpp", StudentAiModelCatalog.ENGINE_ID)
    }
}
