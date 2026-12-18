package com.anirudh.terminal

/**
 * Model metadata and conservative device gating for the first local student model.
 *
 * The model is optional and is never bundled in the APK. Its weights are downloaded
 * only after the learner explicitly chooses to install them.
 */
internal object StudentAiModelCatalog {
    const val MODEL_ID = "qwen3-1.7b-q4-k-m"
    const val MODEL_NAME = "Qwen3 1.7B (Q4_K_M)"
    const val MODEL_FILE_NAME = "Qwen_Qwen3-1.7B-Q4_K_M.gguf"
    const val MODEL_URL =
        "https://huggingface.co/bartowski/Qwen_Qwen3-1.7B-GGUF/resolve/main/Qwen_Qwen3-1.7B-Q4_K_M.gguf"
    const val MODEL_SHA256 =
        "72c5c3cb38fa32d5256e2fe30d03e7a64c6c79e668ad84057e3bd66e250b24fb"

    // Hugging Face reports this file as 1.28 GB. Use a safety margin for download storage.
    const val REQUIRED_FREE_STORAGE_BYTES = 1_800_000_000L
    const val MINIMUM_TOTAL_RAM_BYTES = 6L * 1024L * 1024L * 1024L
    const val RECOMMENDED_TOTAL_RAM_BYTES = 8L * 1024L * 1024L * 1024L
    const val MINIMUM_AVAILABLE_RAM_BYTES = 2L * 1024L * 1024L * 1024L

    const val ENGINE_ID = "llama.cpp"
    const val ENGINE_VERSION = "b5092"
    const val MODEL_LICENSE = "Apache-2.0"
}

internal data class StudentAiDeviceSnapshot(
    val totalRamBytes: Long,
    val availableRamBytes: Long,
    val availableStorageBytes: Long,
    val isLowRamDevice: Boolean
)

internal enum class StudentAiReadiness {
    READY,
    LOW_MEMORY,
    LOW_STORAGE,
    LOW_RAM_DEVICE
}

internal object StudentAiDevicePolicy {
    fun evaluate(device: StudentAiDeviceSnapshot): StudentAiReadiness = when {
        device.isLowRamDevice -> StudentAiReadiness.LOW_RAM_DEVICE
        device.totalRamBytes < StudentAiModelCatalog.MINIMUM_TOTAL_RAM_BYTES ||
            device.availableRamBytes < StudentAiModelCatalog.MINIMUM_AVAILABLE_RAM_BYTES ->
            StudentAiReadiness.LOW_MEMORY
        device.availableStorageBytes < StudentAiModelCatalog.REQUIRED_FREE_STORAGE_BYTES ->
            StudentAiReadiness.LOW_STORAGE
        else -> StudentAiReadiness.READY
    }

    fun isRecommended(device: StudentAiDeviceSnapshot): Boolean =
        evaluate(device) == StudentAiReadiness.READY &&
            device.totalRamBytes >= StudentAiModelCatalog.RECOMMENDED_TOTAL_RAM_BYTES
}
