package com.anirudh.terminal

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

internal data class RestoreFileReplacement(val source: File?, val target: File)
internal data class RestorePreferenceReplacement(val name: String, val sourceXml: File?)
internal data class BackupRestoreTransactionResult(val filesChanged: Int, val preferencesChanged: Int)

/**
 * Journaled restore transaction. Original targets are copied to private rollback storage
 * before an APPLYING journal is committed and before any live target is changed.
 */
internal class BackupRestoreTransaction(
    private val context: Context,
    private val allowedFileRoot: File = context.filesDir,
    private val allowedStagingRoot: File = File(context.noBackupFilesDir, "restore-staging"),
    private val transactionRoot: File = File(context.noBackupFilesDir, "restore-transactions"),
    private val afterApplyOperation: ((Int) -> Unit)? = null,
    private val beforeRollbackOperation: ((Int) -> Unit)? = null
) {
    private data class ValidatedFileOperation(val relativeTarget: String, val source: File?)
    private data class ValidatedPreferenceOperation(val name: String, val source: File?)
    private data class JournalFile(val relativeTarget: String, val hadOriginal: Boolean)
    private data class JournalPreference(val name: String, val hadOriginal: Boolean)
    private data class Journal(val state: String, val files: List<JournalFile>, val preferences: List<JournalPreference>)
    private data class CopyBudget(var bytes: Long = 0L, var entries: Int = 0)

    private val fileRoot: File get() = allowedFileRoot.canonicalFile
    private val stagingRoot: File get() = allowedStagingRoot.canonicalFile
    private val journalRoot: File get() = transactionRoot.canonicalFile

    fun apply(
        stageDirectory: File,
        fileReplacements: List<RestoreFileReplacement>,
        preferenceReplacements: List<RestorePreferenceReplacement>
    ): BackupRestoreTransactionResult {
        if (Files.isSymbolicLink(allowedFileRoot.toPath()) ||
            Files.isSymbolicLink(allowedStagingRoot.toPath())
        ) {
            throw IOException("Restore roots cannot be symbolic links.")
        }
        val stage = canonicalUnder(stageDirectory, stagingRoot, "restore staging directory")
        if (!stage.isDirectory) throw IOException("Restore staging directory is missing.")
        if (fileReplacements.isEmpty() && preferenceReplacements.isEmpty()) {
            throw IOException("There is nothing to restore from this backup.")
        }
        if (fileReplacements.size + preferenceReplacements.size > MAX_OPERATIONS) {
            throw IOException("Restore contains too many operations.")
        }

        val files = validateFileOperations(stage, fileReplacements)
        val preferences = validatePreferenceOperations(stage, preferenceReplacements)

        if (!journalRoot.exists() && !journalRoot.mkdirs()) {
            throw IOException("Could not create private restore transaction storage.")
        }
        if (Files.isSymbolicLink(transactionRoot.toPath())) {
            throw IOException("Restore transaction storage cannot be a symbolic link.")
        }

        val transactionDirectory = File(journalRoot, UUID.randomUUID().toString())
        if (!transactionDirectory.mkdirs()) throw IOException("Could not create restore transaction.")

        var journalWritten = false
        var journal: Journal? = null
        try {
            val backupFiles = File(transactionDirectory, "backups/files")
            val preparedFiles = File(transactionDirectory, "prepared/files")
            val backupPreferences = File(transactionDirectory, "backups/preferences")
            val preparedPreferences = File(transactionDirectory, "prepared/preferences")
            listOf(backupFiles, preparedFiles, backupPreferences, preparedPreferences).forEach {
                if (!it.mkdirs() && !it.isDirectory) throw IOException("Could not prepare restore transaction storage.")
            }

            val backupFileBudget = CopyBudget()
            val preparedFileBudget = CopyBudget()
            val backupPreferenceBudget = CopyBudget()
            val preparedPreferenceBudget = CopyBudget()

            val journalFiles = files.mapIndexed { index, operation ->
                val target = resolveFileTarget(operation.relativeTarget)
                val hadOriginal = target.exists()
                if (hadOriginal) {
                    copyNode(target, File(backupFiles, index.toString()), backupFileBudget, MAX_COPY_BYTES)
                }
                operation.source?.let { source ->
                    copyNode(source, File(preparedFiles, index.toString()), preparedFileBudget, MAX_COPY_BYTES)
                }
                JournalFile(operation.relativeTarget, hadOriginal)
            }

            val journalPreferences = preferences.mapIndexed { index, operation ->
                val target = resolvePreferenceFile(operation.name)
                flushPreference(operation.name)
                val hadOriginal = target.exists()
                if (hadOriginal) {
                    target.inputStream().use { input -> SharedPreferencesRestoreCodec.decode(input) }
                    copyNode(target, File(backupPreferences, "$index.xml"), backupPreferenceBudget, MAX_PREFERENCE_TOTAL_BYTES)
                }
                operation.source?.let { source ->
                    copyNode(source, File(preparedPreferences, "$index.xml"), preparedPreferenceBudget, MAX_PREFERENCE_TOTAL_BYTES)
                }
                JournalPreference(operation.name, hadOriginal)
            }

            journal = Journal("APPLYING", journalFiles, journalPreferences)
            writeJournal(transactionDirectory, journal)
            journalWritten = true

            var appliedCount = 0
            files.forEachIndexed { index, operation ->
                val target = resolveFileTarget(operation.relativeTarget)
                deleteIfExists(target)
                if (operation.source != null) movePrepared(File(preparedFiles, index.toString()), target)
                appliedCount++
                afterApplyOperation?.invoke(appliedCount)
            }

            preferences.forEachIndexed { index, operation ->
                val prepared = File(preparedPreferences, "$index.xml")
                if (operation.source != null) {
                    SharedPreferencesRestoreCodec.apply(context, operation.name, prepared.inputStream())
                } else {
                    clearPreference(operation.name)
                }
                appliedCount++
                afterApplyOperation?.invoke(appliedCount)
            }

            writeJournal(transactionDirectory, journal.copy(state = "COMMITTED"))
        } catch (error: Exception) {
            if (journalWritten && journal != null) {
                try {
                    rollback(transactionDirectory, journal)
                } catch (rollbackError: Exception) {
                    val pending = IOException(
                        "Restore failed and rollback is pending. Reopen the app before continuing to edit data.",
                        error
                    )
                    pending.addSuppressed(rollbackError)
                    (context.applicationContext as? AnirudhTerminalApplication)
                        ?.requireRecovery(pending.message ?: "Restore rollback is pending.")
                    throw pending
                }
            }
            transactionDirectory.deleteRecursively()
            throw IOException("Restore failed. Previous app data was restored and left in place.", error)
        }

        // A committed journal is safe to clean later if deletion is interrupted.
        transactionDirectory.deleteRecursively()
        return BackupRestoreTransactionResult(files.size, preferences.size)
    }

    /** Run before screens or ViewModels read affected SharedPreferences. */
    fun recoverPending() {
        if (!journalRoot.exists()) return
        if (Files.isSymbolicLink(transactionRoot.toPath())) {
            throw IOException("Restore transaction storage cannot be a symbolic link.")
        }
        val directories = journalRoot.listFiles()
            ?: throw IOException("Could not inspect pending restore transactions.")
        directories.forEach { directory ->
            if (!directory.isDirectory || Files.isSymbolicLink(directory.toPath())) {
                throw IOException("Unexpected entry in restore transaction storage.")
            }
            val journalFile = File(directory, JOURNAL_FILE)
            if (!journalFile.exists()) {
                // No live target is changed until the complete journal is atomically written.
                directory.deleteRecursively()
                return@forEach
            }
            val journal = readJournal(directory)
            when (journal.state) {
                "COMMITTED" -> directory.deleteRecursively()
                "APPLYING" -> {
                    rollback(directory, journal)
                    directory.deleteRecursively()
                }
                else -> throw IOException("Unknown restore transaction state.")
            }
        }
    }

    private fun validateFileOperations(
        stage: File,
        replacements: List<RestoreFileReplacement>
    ): List<ValidatedFileOperation> {
        val validated = replacements.map { replacement ->
            val target = canonicalUnder(replacement.target, fileRoot, "restore target")
            val relative = fileRoot.toPath().relativize(target.toPath()).toString()
                .replace(File.separatorChar, '/')
            validateRelativeTarget(relative)
            val source = replacement.source?.let {
                canonicalUnder(it, stage, "staged restore file").also { file ->
                    if (!file.exists()) throw IOException("A staged restore file is missing.")
                }
            }
            ValidatedFileOperation(relative, source)
        }
        val targets = validated.map { resolveFileTarget(it.relativeTarget).toPath() }
        for (i in targets.indices) {
            for (j in i + 1 until targets.size) {
                if (targets[i].startsWith(targets[j]) || targets[j].startsWith(targets[i])) {
                    throw IOException("Restore targets overlap and cannot be applied safely.")
                }
            }
        }
        return validated
    }

    private fun validatePreferenceOperations(
        stage: File,
        replacements: List<RestorePreferenceReplacement>
    ): List<ValidatedPreferenceOperation> {
        val names = hashSetOf<String>()
        return replacements.map { replacement ->
            if (!SharedPreferencesRestoreCodec.isRestorablePreferenceName(replacement.name)) {
                throw IOException("This preference file is not part of the supported restore scope.")
            }
            if (!names.add(replacement.name)) throw IOException("Duplicate preference restore target.")
            val source = replacement.sourceXml?.let {
                canonicalUnder(it, stage, "staged preference file").also { file ->
                    if (!file.isFile || file.name != "\${replacement.name}.xml") {
                        throw IOException("Staged preference file name does not match its target.")
                    }
                    file.inputStream().use { input -> SharedPreferencesRestoreCodec.decode(input) }
                }
            }
            ValidatedPreferenceOperation(replacement.name, source)
        }
    }

    private fun flushPreference(name: String) {
        val saved = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().commit()
        if (!saved) throw IOException("Could not flush current preferences before restore.")
    }

    private fun clearPreference(name: String) {
        val saved = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        if (!saved) throw IOException("Could not clear restored preference data.")
    }

    private fun rollback(transactionDirectory: File, journal: Journal) {
        var step = 0
        journal.files.indices.reversed().forEach { index ->
            beforeRollbackOperation?.invoke(++step)
            val operation = journal.files[index]
            val target = resolveFileTarget(operation.relativeTarget)
            if (operation.hadOriginal) {
                val backup = File(transactionDirectory, "backups/files/$index")
                if (!backup.exists()) throw IOException("Restore rollback file is missing.")
                deleteIfExists(target)
                copyNode(backup, target, CopyBudget(), MAX_COPY_BYTES)
            } else {
                deleteIfExists(target)
            }
        }

        journal.preferences.indices.reversed().forEach { index ->
            beforeRollbackOperation?.invoke(++step)
            val operation = journal.preferences[index]
            if (operation.hadOriginal) {
                val backup = File(transactionDirectory, "backups/preferences/$index.xml")
                if (!backup.isFile) throw IOException("Restore rollback preferences are missing.")
                SharedPreferencesRestoreCodec.apply(context, operation.name, backup.inputStream())
            } else {
                clearPreference(operation.name)
            }
        }
    }

    private fun writeJournal(directory: File, journal: Journal) {
        val files = JSONArray()
        journal.files.forEach { operation ->
            files.put(JSONObject().put("target", operation.relativeTarget).put("hadOriginal", operation.hadOriginal))
        }
        val preferences = JSONArray()
        journal.preferences.forEach { operation ->
            preferences.put(JSONObject().put("name", operation.name).put("hadOriginal", operation.hadOriginal))
        }
        val json = JSONObject()
            .put("version", JOURNAL_VERSION)
            .put("state", journal.state)
            .put("files", files)
            .put("preferences", preferences)
        val bytes = json.toString().toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_JOURNAL_BYTES) throw IOException("Restore journal exceeds its size limit.")

        val temporary = File(directory, "$JOURNAL_FILE.tmp")
        FileOutputStream(temporary).use { output ->
            output.write(bytes)
            output.fd.sync()
        }
        val destination = File(directory, JOURNAL_FILE)
        try {
            Files.move(temporary.toPath(), destination.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(temporary.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun readJournal(directory: File): Journal {
        val file = File(directory, JOURNAL_FILE)
        if (Files.isSymbolicLink(file.toPath())) throw IOException("Restore journal cannot be a symbolic link.")
        val bytes = readBounded(file, MAX_JOURNAL_BYTES)
        val json = try {
            JSONObject(String(bytes, Charsets.UTF_8))
        } catch (error: Exception) {
            throw IOException("Restore journal is damaged.", error)
        }
        if (json.length() != 4 || json.getInt("version") != JOURNAL_VERSION) {
            throw IOException("Unsupported restore journal format.")
        }
        val state = json.getString("state")
        if (state != "APPLYING" && state != "COMMITTED") throw IOException("Invalid restore journal state.")

        val filesArray = json.getJSONArray("files")
        val preferencesArray = json.getJSONArray("preferences")
        if (filesArray.length() + preferencesArray.length() > MAX_OPERATIONS) {
            throw IOException("Restore journal contains too many operations.")
        }

        val files = buildList {
            val seen = hashSetOf<String>()
            for (index in 0 until filesArray.length()) {
                val item = filesArray.getJSONObject(index)
                if (item.length() != 2) throw IOException("Invalid restore journal file record.")
                val relative = item.getString("target")
                validateRelativeTarget(relative)
                if (!seen.add(relative)) throw IOException("Duplicate restore journal file target.")
                add(JournalFile(relative, item.getBoolean("hadOriginal")))
            }
        }
        val filePaths = files.map { resolveFileTarget(it.relativeTarget).toPath() }
        for (i in filePaths.indices) {
            for (j in i + 1 until filePaths.size) {
                if (filePaths[i].startsWith(filePaths[j]) || filePaths[j].startsWith(filePaths[i])) {
                    throw IOException("Restore journal contains overlapping file targets.")
                }
            }
        }
        val preferences = buildList {
            val seen = hashSetOf<String>()
            for (index in 0 until preferencesArray.length()) {
                val item = preferencesArray.getJSONObject(index)
                if (item.length() != 2) throw IOException("Invalid restore journal preference record.")
                val name = item.getString("name")
                if (!SharedPreferencesRestoreCodec.isRestorablePreferenceName(name) || !seen.add(name)) {
                    throw IOException("Invalid restore journal preference target.")
                }
                add(JournalPreference(name, item.getBoolean("hadOriginal")))
            }
        }
        return Journal(state, files, preferences)
    }

    private fun validateRelativeTarget(relative: String) {
        if (relative.isBlank() || relative.startsWith("/") || relative.contains('\\') ||
            relative.split('/').any { it.isBlank() || it == "." || it == ".." }
        ) {
            throw IOException("Restore journal contains an unsafe target path.")
        }
        val allowed = relative == "projects" || relative.startsWith("projects/") ||
            relative == ".mkshrc" ||
            relative == "bin" || relative.startsWith("bin/") ||
            relative == ".config" || relative.startsWith(".config/") ||
            relative == ".local" || relative.startsWith(".local/")
        if (!allowed) throw IOException("Restore target is outside the supported project and terminal scope.")
        resolveFileTarget(relative)
    }

    private fun resolveFileTarget(relative: String): File {
        val root = fileRoot
        val raw = File(root, relative).absoluteFile
        if (!raw.toPath().normalize().startsWith(root.toPath())) {
            throw IOException("Restore target escapes app-private storage.")
        }
        ensureNoSymlinkPath(raw, root)
        val canonical = raw.canonicalFile
        if (canonical == root || !canonical.toPath().startsWith(root.toPath())) {
            throw IOException("Restore target escapes app-private storage.")
        }
        return canonical
    }

    private fun resolvePreferenceFile(name: String): File {
        if (!SharedPreferencesRestoreCodec.isRestorablePreferenceName(name)) {
            throw IOException("Unsupported preference restore target.")
        }
        val rawRoot = File(context.applicationInfo.dataDir, "shared_prefs")
        if (Files.isSymbolicLink(rawRoot.toPath())) {
            throw IOException("SharedPreferences storage cannot be a symbolic link.")
        }
        val root = rawRoot.canonicalFile
        val raw = File(root, "$name.xml").absoluteFile
        ensureNoSymlinkPath(raw, root)
        val canonical = raw.canonicalFile
        if (!canonical.toPath().startsWith(root.toPath())) {
            throw IOException("Preference restore target escapes app-private storage.")
        }
        return canonical
    }

    private fun canonicalUnder(candidate: File, root: File, label: String): File {
        val canonicalRoot = root.canonicalFile
        val absolute = candidate.absoluteFile
        if (!absolute.toPath().normalize().startsWith(canonicalRoot.toPath())) {
            throw IOException("$label is outside its permitted directory.")
        }
        ensureNoSymlinkPath(absolute, canonicalRoot)
        val canonical = absolute.canonicalFile
        if (canonical == canonicalRoot || !canonical.toPath().startsWith(canonicalRoot.toPath())) {
            throw IOException("$label is outside its permitted directory.")
        }
        return canonical
    }

    private fun ensureNoSymlinkPath(path: File, root: File) {
        var current: File? = path.absoluteFile
        while (current != null && current != root) {
            if (Files.isSymbolicLink(current.toPath())) {
                throw IOException("Symbolic links are not allowed in restore paths.")
            }
            current = current.parentFile
        }
        if (current != root) throw IOException("Restore path is outside its permitted directory.")
    }

    private fun copyNode(source: File, target: File, budget: CopyBudget, maxBytes: Long) {
        if (Files.isSymbolicLink(source.toPath())) throw IOException("Symbolic links are not supported in restore data.")
        if (target.exists()) throw IOException("Restore copy destination already exists.")
        budget.entries++
        if (budget.entries > MAX_COPY_ENTRIES) throw IOException("Restore contains too many filesystem entries.")

        when {
            source.isDirectory -> {
                if (!target.mkdirs() && !target.isDirectory) throw IOException("Could not create restore directory.")
                val children = source.listFiles() ?: throw IOException("Could not read restore directory.")
                children.sortedBy { it.name }.forEach { child ->
                    copyNode(child, File(target, child.name), budget, maxBytes)
                }
                if (source.canExecute() && !target.setExecutable(true, true)) {
                    throw IOException("Could not preserve directory access permissions.")
                }
            }
            source.isFile -> {
                target.parentFile?.let { parent ->
                    if (!parent.exists() && !parent.mkdirs()) throw IOException("Could not create restore folder.")
                }
                FileInputStream(source).use { input ->
                    FileOutputStream(target).use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            if (count == 0) continue
                            if (budget.bytes > maxBytes - count) throw IOException("Restore copy exceeds the size limit.")
                            budget.bytes += count
                            output.write(buffer, 0, count)
                        }
                        output.fd.sync()
                    }
                }
                if (source.canExecute() && !target.setExecutable(true, true)) {
                    throw IOException("Could not preserve executable file permission.")
                }
            }
            else -> throw IOException("Unsupported filesystem entry in restore data.")
        }
    }

    private fun movePrepared(source: File, target: File) {
        target.parentFile?.let { parent ->
            if (!parent.exists() && !parent.mkdirs()) throw IOException("Could not create restore target folder.")
        }
        ensureNoSymlinkPath(target, fileRoot)
        try {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(source.toPath(), target.toPath())
        }
    }

    private fun deleteIfExists(target: File) {
        ensureNoSymlinkPath(target, fileRoot)
        if (target.exists() && !target.deleteRecursively()) throw IOException("Could not replace an existing app file.")
    }

    private fun readBounded(file: File, maximum: Int): ByteArray {
        val output = ByteArrayOutputStream()
        FileInputStream(file).use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) continue
                if (output.size() > maximum - count) throw IOException("Restore journal exceeds its size limit.")
                output.write(buffer, 0, count)
            }
        }
        return output.toByteArray()
    }

    private companion object {
        const val JOURNAL_FILE = "journal.json"
        const val JOURNAL_VERSION = 1
        const val MAX_JOURNAL_BYTES = 1024 * 1024
        const val MAX_OPERATIONS = 100
        const val MAX_COPY_ENTRIES = 10_000
        const val MAX_COPY_BYTES = 1024L * 1024L * 1024L
        const val MAX_PREFERENCE_TOTAL_BYTES = 16L * 1024L * 1024L
    }
}
