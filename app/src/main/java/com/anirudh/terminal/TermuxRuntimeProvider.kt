package com.anirudh.terminal

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.PackageInfo
import android.os.Build
import java.security.MessageDigest

/**
 * Optional trusted-runtime adapter for the official Termux app.
 *
 * This is NOT a sandbox. Commands run with Termux's own app identity and filesystem
 * permissions. This class only discovers readiness and constructs an explicit intent;
 * it does not start the service or silently change Termux settings.
 */
internal class TermuxRuntimeProvider : ProjectRuntimeProvider {
    override val id: String = PROVIDER_ID

    override fun inspect(
        context: Context,
        userConfirmedExternalCommandSetup: Boolean
    ): RuntimeProviderStatus {
        val packageInfo = try {
            context.packageManager.getPackageInfo(PACKAGE_NAME, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            return RuntimeProviderStatus(
                id, DISPLAY_NAME, RuntimeProviderState.NOT_INSTALLED, null,
                "Install Termux from its official distribution source before connecting it.",
                canPrepareCommandForReview = false
            )
        }

        val version = packageInfo.versionName ?: packageInfo.longVersionCodeCompat()
        if (context.checkSelfPermission(RUN_COMMAND_PERMISSION) != PackageManager.PERMISSION_GRANTED) {
            return RuntimeProviderStatus(
                id, DISPLAY_NAME, RuntimeProviderState.PERMISSION_REQUIRED, version,
                "Termux is installed, but the RUN_COMMAND permission has not been granted to ANIRUDH TERMINAL.",
                canPrepareCommandForReview = false
            )
        }

        if (!userConfirmedExternalCommandSetup) {
            return RuntimeProviderStatus(
                id, DISPLAY_NAME, RuntimeProviderState.USER_SETUP_CONFIRMATION_REQUIRED, version,
                "Confirm that Termux external-app command access has been enabled in Termux settings. The app cannot verify that private setting itself.",
                canPrepareCommandForReview = false
            )
        }

        return RuntimeProviderStatus(
            id, DISPLAY_NAME, RuntimeProviderState.READY_FOR_COMMAND_REVIEW, version,
            "Termux is ready for a per-command review. Commands run in Termux's trusted app context, not in ANIRUDH TERMINAL's isolated sandbox.",
            canPrepareCommandForReview = true
        )
    }

    /**
     * Build, but do not launch, the official RUN_COMMAND request.
     * Call only after a visible command preview and explicit user approval.
     */
    fun createApprovedCommandIntent(
        request: TermuxCommandRequest,
        approval: TermuxCommandApproval
    ): Intent {
        request.validate()
        require(approval.requestFingerprint == request.fingerprint()) {
            "Approval does not match this exact command request."
        }
        return Intent(ACTION_RUN_COMMAND).apply {
            setPackage(PACKAGE_NAME)
            putExtra(EXTRA_COMMAND_PATH, request.commandPath)
            putExtra(EXTRA_ARGUMENTS, request.arguments.toTypedArray())
            putExtra(EXTRA_WORKDIR, request.workingDirectory)
            request.stdin?.let { putExtra(EXTRA_STDIN, it) }
            putExtra(EXTRA_BACKGROUND, request.background)
        }
    }

    companion object {
        const val PACKAGE_NAME = "com.termux"
        const val DISPLAY_NAME = "Termux trusted runtime"
        const val RUN_COMMAND_PERMISSION = "com.termux.permission.RUN_COMMAND"
        const val ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND"

        const val EXTRA_COMMAND_PATH = "com.termux.RUN_COMMAND_PATH"
        const val EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
        const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
        const val EXTRA_STDIN = "com.termux.RUN_COMMAND_STDIN"
        const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"

        private const val PROVIDER_ID = "termux"
    }
}

internal data class TermuxCommandRequest(
    val commandPath: String,
    val arguments: List<String>,
    val workingDirectory: String,
    val stdin: String? = null,
    val background: Boolean = true
) {
    fun validate() {
        require(commandPath.isNotBlank() && commandPath.startsWith('/')) {
            "Command path must be absolute."
        }
        require(commandPath.startsWith("/data/data/com.termux/files/usr/") ||
            commandPath.startsWith("/data/user/0/com.termux/files/usr/")) {
            "Command must resolve inside the official Termux prefix."
        }
        require(commandPath.split('/').none { it == ".." || it == "." }) {
            "Command path traversal is not allowed."
        }
        require(arguments.none { it.contains('\u0000') }) { "Command arguments contain an invalid NUL character." }
        require(workingDirectory.startsWith("/data/data/com.termux/files/home/") ||
            workingDirectory.startsWith("/data/user/0/com.termux/files/home/")) {
            "Working directory must remain inside Termux home."
        }
        require(workingDirectory.split('/').none { it == ".." || it == "." }) {
            "Working directory traversal is not allowed."
        }
        require(stdin == null || !stdin.contains('\u0000')) { "Standard input contains an invalid NUL character." }
    }
}

internal data class TermuxCommandApproval internal constructor(val requestFingerprint: String) {
    companion object {
        /** Create this only from the explicit command-review confirmation action. */
        fun approve(request: TermuxCommandRequest): TermuxCommandApproval {
            request.validate()
            return TermuxCommandApproval(request.fingerprint())
        }
    }
}

private fun TermuxCommandRequest.fingerprint(): String {
    val fields = listOf(commandPath, arguments.size.toString()) + arguments +
        listOf(workingDirectory, stdin.orEmpty(), background.toString())
    val canonical = fields.joinToString("") { "${it.length}:$it" }
    return MessageDigest.getInstance("SHA-256")
        .digest(canonical.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
}

private fun PackageInfo.longVersionCodeCompat(): String =
    if (Build.VERSION.SDK_INT >= 28) longVersionCode.toString() else versionCode.toString()
