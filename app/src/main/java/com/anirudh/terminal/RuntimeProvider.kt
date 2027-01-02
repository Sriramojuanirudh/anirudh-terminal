package com.anirudh.terminal

import android.content.Context

internal enum class RuntimeProviderState {
    NOT_INSTALLED,
    PERMISSION_REQUIRED,
    USER_SETUP_CONFIRMATION_REQUIRED,
    READY_FOR_COMMAND_REVIEW
}

internal data class RuntimeProviderStatus(
    val providerId: String,
    val displayName: String,
    val state: RuntimeProviderState,
    val installedVersion: String?,
    val detail: String,
    /** True means the provider may present a command for a separate, per-command approval. */
    val canPrepareCommandForReview: Boolean
)

internal interface ProjectRuntimeProvider {
    val id: String
    fun inspect(context: Context, userConfirmedExternalCommandSetup: Boolean = false): RuntimeProviderStatus
}
