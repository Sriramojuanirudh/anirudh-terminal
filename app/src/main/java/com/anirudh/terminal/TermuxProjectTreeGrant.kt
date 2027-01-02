package com.anirudh.terminal

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile

internal enum class ProjectTreeGrantState {
    READY,
    INVALID_TREE_URI,
    NOT_PERSISTED,
    READ_ONLY,
    TREE_UNAVAILABLE
}

internal data class ProjectTreeGrantStatus(
    val state: ProjectTreeGrantState,
    val canRead: Boolean,
    val canWrite: Boolean,
    val detail: String
)

/**
 * Validates a user-selected SAF tree. It deliberately keeps the content URI as an opaque
 * capability: callers must not convert it into a guessed filesystem path for Termux.
 */
internal object TermuxProjectTreeGrant {
    fun persistSelection(context: Context, uri: Uri, resultFlags: Int) {
        require(uri.scheme == ContentResolver.SCHEME_CONTENT && DocumentsContract.isTreeUri(uri)) {
            "Select a folder through Android's folder picker."
        }
        val grantFlags = resultFlags and
            (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        require((grantFlags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0) {
            "Read access to the selected project folder is required."
        }
        require((grantFlags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION) != 0) {
            "Write access is required for safe two-way project synchronization."
        }
        context.contentResolver.takePersistableUriPermission(uri, grantFlags)
    }

    fun inspect(context: Context, uri: Uri): ProjectTreeGrantStatus {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT || !DocumentsContract.isTreeUri(uri)) {
            return status(ProjectTreeGrantState.INVALID_TREE_URI, false, false,
                "The selected location is not a Storage Access Framework folder.")
        }
        val permission = context.contentResolver.persistedUriPermissions
            .firstOrNull { it.uri == uri }
            ?: return status(ProjectTreeGrantState.NOT_PERSISTED, false, false,
                "The folder permission is not persisted. Select the folder again.")
        val canRead = permission.isReadPermission
        val canWrite = permission.isWritePermission
        if (!canRead || !canWrite) {
            return status(ProjectTreeGrantState.READ_ONLY, canRead, canWrite,
                "Two-way sync requires both read and write access.")
        }
        val tree = DocumentFile.fromTreeUri(context, uri)
        if (tree == null || !tree.exists() || !tree.isDirectory || !tree.canRead() || !tree.canWrite()) {
            return status(ProjectTreeGrantState.TREE_UNAVAILABLE, canRead, canWrite,
                "The selected folder is unavailable or the provider denied access.")
        }
        return status(ProjectTreeGrantState.READY, true, true,
            "Folder access is available through SAF. Its URI is not treated as a Termux filesystem path.")
    }

    private fun status(
        state: ProjectTreeGrantState,
        canRead: Boolean,
        canWrite: Boolean,
        detail: String
    ) = ProjectTreeGrantStatus(state, canRead, canWrite, detail)
}
