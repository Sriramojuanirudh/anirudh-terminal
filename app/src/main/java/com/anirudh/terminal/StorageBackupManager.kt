package com.anirudh.terminal

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Creates a user-controlled backup in a folder explicitly selected with Android's
 * Storage Access Framework. The app's private working data remains the source of truth.
 */
internal data class BackupRestoreStage(
    val id: String,
    val verifiedFiles: Int,
    val totalBytes: Long
)

internal class StorageBackupManager(private val context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun selectedFolderUri(): Uri? =
        preferences.getString(KEY_TREE_URI, null)?.let(Uri::parse)

    fun rememberFolder(uri: Uri) {
        preferences.edit().putString(KEY_TREE_URI, uri.toString()).apply()
    }

    fun forgetFolder() {
        preferences.edit().remove(KEY_TREE_URI).apply()
    }

    fun folderName(): String? {
        val uri = selectedFolderUri() ?: return null
        return DocumentFile.fromTreeUri(context, uri)?.name
    }

    fun verifyBackup(uri: Uri): BackupArchiveVerification {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Could not open the selected backup.")
        return input.use(BackupArchiveVerifier::verify)
    }

    fun prepareRestore(uri: Uri): BackupRestoreStage {
        val stagingParent = File(context.noBackupFilesDir, "restore-staging")
        if (!stagingParent.exists() && !stagingParent.mkdirs()) {
            throw IOException("Could not create private restore staging storage.")
        }
        stagingParent.listFiles()?.filter { candidate ->
            candidate.isDirectory && System.currentTimeMillis() - candidate.lastModified() > RESTORE_STAGE_MAX_AGE_MS
        }?.forEach { expired -> expired.deleteRecursively() }
        val id = UUID.randomUUID().toString()
        val stageDirectory = File(stagingParent, id)
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Could not open the selected backup.")
        return try {
            val result = input.use { BackupArchiveVerifier.verifyAndStage(it, stageDirectory) }
            BackupRestoreStage(id, result.verifiedFiles, result.totalBytes)
        } catch (error: Exception) {
            stageDirectory.deleteRecursively()
            throw error
        }
    }

    fun discardRestoreStage(id: String) {
        if (!id.matches(Regex("[0-9a-fA-F-]{36}"))) {
            throw IOException("Invalid restore staging identifier.")
        }
        val parent = File(context.noBackupFilesDir, "restore-staging").canonicalFile
        val stage = File(parent, id).canonicalFile
        if (stage.parentFile != parent) throw IOException("Invalid restore staging location.")
        if (stage.exists() && !stage.deleteRecursively()) {
            throw IOException("Could not discard staged restore files.")
        }
    }

    fun applyRestore(id: String): BackupRestoreTransactionResult {
        val parsedId = try {
            UUID.fromString(id).toString()
        } catch (error: Exception) {
            throw IOException("Invalid restore staging identifier.", error)
        }
        if (!parsedId.equals(id, ignoreCase = true)) throw IOException("Invalid restore staging identifier.")

        val stagingParent = File(context.noBackupFilesDir, "restore-staging")
        if (Files.isSymbolicLink(stagingParent.toPath())) {
            throw IOException("Restore staging storage cannot be a symbolic link.")
        }
        val parent = stagingParent.canonicalFile
        val rawStage = File(parent, id)
        if (Files.isSymbolicLink(rawStage.toPath())) throw IOException("Restore stage cannot be a symbolic link.")
        val stage = rawStage.canonicalFile
        if (stage.parentFile != parent || !stage.isDirectory) {
            throw IOException("The prepared restore is no longer available.")
        }

        val projectsStage = File(stage, "projects")
        if (Files.isSymbolicLink(projectsStage.toPath())) throw IOException("Project staging cannot be a symbolic link.")
        if (!projectsStage.exists() && !projectsStage.mkdirs()) {
            throw IOException("Could not prepare the restored project workspace.")
        }
        val fileReplacements = mutableListOf(
            RestoreFileReplacement(projectsStage, File(context.filesDir, "projects"))
        )

        val terminalStage = File(stage, "terminal")
        if (Files.isSymbolicLink(terminalStage.toPath())) {
            throw IOException("Terminal staging cannot be a symbolic link.")
        }
        listOf(".mkshrc", "bin", ".config", ".local").forEach { name ->
            val source = File(terminalStage, name)
            if (source.exists()) {
                fileReplacements += RestoreFileReplacement(source, File(context.filesDir, name))
            }
        }

        val learningStage = File(stage, "learning")
        if (Files.isSymbolicLink(learningStage.toPath())) {
            throw IOException("Learning staging cannot be a symbolic link.")
        }
        val preferenceFiles = learningStage.listFiles()?.sortedBy { it.name } ?: emptyList()
        if (preferenceFiles.any { file ->
                !file.isFile || Files.isSymbolicLink(file.toPath()) || !file.name.endsWith(".xml")
            }
        ) {
            throw IOException("The staged learning data contains an unsupported file.")
        }

        val preferenceNames = preferenceFiles.map { it.name.removeSuffix(".xml") }
        if (preferenceNames.any { !SharedPreferencesRestoreCodec.isRestorablePreferenceName(it) }) {
            throw IOException("The backup contains a preference file outside the supported restore scope.")
        }

        val backupProfileIds = BackupProfileMapper.collectProfileIds(preferenceNames.toSet())
        val profileMapping = if (backupProfileIds.isEmpty()) {
            emptyMap()
        } else {
            val profileStore = LocalProfileStore(context)
            val localProfiles = profileStore.profiles()
            BackupProfileMapper.createIdMapping(
                backupProfileIds = backupProfileIds,
                localProfileIds = localProfiles.map { it.id }.toSet(),
                activeProfileId = profileStore.activeProfile()?.id
            )
        }
        val preferenceReplacements = preferenceFiles.map { file ->
            val sourceName = file.name.removeSuffix(".xml")
            val targetName = BackupProfileMapper.remapPreferenceName(sourceName, profileMapping)
            RestorePreferenceReplacement(targetName, file)
        }

        val result = BackupRestoreTransaction(context).apply(
            stageDirectory = stage,
            fileReplacements = fileReplacements,
            preferenceReplacements = preferenceReplacements
        )
        stage.deleteRecursively()
        return result
    }

    fun createBackup(): String {
        val treeUri = selectedFolderUri()
            ?: throw IOException("Choose an AnirudhTerminal folder first.")
        val root = DocumentFile.fromTreeUri(context, treeUri)
            ?: throw IOException("The selected folder is no longer available.")
        if (!root.canWrite()) throw IOException("The selected folder is read-only. Choose another folder.")

        val backups = root.findFile("Backups")?.takeIf { it.isDirectory }
            ?: root.createDirectory("Backups")
            ?: throw IOException("Could not create the Backups folder.")

        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(Date())
        val fileName = "anirudh-terminal-backup-$stamp.zip"
        val destination = backups.createFile("application/zip", fileName)
            ?: throw IOException("Could not create the backup file.")

        try {
            val output = context.contentResolver.openOutputStream(destination.uri, "w")
                ?: throw IOException("Could not open the backup destination.")
            output.use { stream ->
                ZipOutputStream(stream).use { zip ->
                    val filesRoot = context.filesDir
                    val fileRecords = mutableListOf<JSONObject>()
                    fileRecords += addDirectory(zip, File(filesRoot, "projects"), "Projects")
                    listOf(".mkshrc", "bin", ".config", ".local").forEach { name ->
                        val file = File(filesRoot, name)
                        if (file.isDirectory) {
                            fileRecords += addDirectory(zip, file, "Terminal/$name")
                        } else if (file.isFile) {
                            addFile(zip, file, "Terminal/$name")?.let(fileRecords::add)
                        }
                    }
                    fileRecords += addLearningPreferences(zip)

                    val manifest = JSONObject()
                        .put("product", "Anirudh Terminal")
                        .put("backupVersion", 1)
                        .put("createdAt", System.currentTimeMillis())
                        .put("contents", listOf("Projects", "Terminal configuration", "Learning progress and achievements"))
                        .put("files", JSONArray(fileRecords))
                        .put("integrityAlgorithm", "SHA-256")
                        .put("privacy", "Created locally. No cloud upload. Command history, encrypted profile registry and Android Keystore keys are intentionally excluded. Review project files and shell configuration for secrets before sharing the archive.")
                    zip.putNextEntry(ZipEntry("BACKUP-INFO.json"))
                    zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                }
            }
        } catch (error: Exception) {
            destination.delete()
            throw error
        }
        return destination.uri.toString()
    }

    private fun addLearningPreferences(zip: ZipOutputStream): List<JSONObject> {
        val directory = File(context.applicationInfo.dataDir, "shared_prefs")
        return directory.listFiles()?.filter { file ->
            file.isFile && (
                file.name.startsWith("terminal_learning_") && file.name.endsWith(".xml") ||
                file.name == "terminal_learning.xml" ||
                file.name.startsWith("terminal_assessment_") ||
                file.name.startsWith("terminal_achievements_") ||
                file.name.startsWith("terminal_practice_") ||
                file.name == "terminal_preferences.xml"
            )
        }?.sortedBy { it.name }?.mapNotNull { file ->
            addFile(zip, file, "Learning/" + file.name)
        } ?: emptyList()
    }

    private fun addDirectory(zip: ZipOutputStream, directory: File, archivePath: String): List<JSONObject> {
        if (!directory.isDirectory) return emptyList()
        return directory.walkTopDown()
            .filter { it.isFile && !java.nio.file.Files.isSymbolicLink(it.toPath()) }
            .mapNotNull { file ->
                val relative = directory.toPath().relativize(file.toPath()).toString()
                    .replace(File.separatorChar, '/')
                addFile(zip, file, "$archivePath/$relative")
            }.toList()
    }

    private fun addFile(zip: ZipOutputStream, file: File, archivePath: String): JSONObject? {
        if (!file.isFile || java.nio.file.Files.isSymbolicLink(file.toPath())) return null
        zip.putNextEntry(ZipEntry(archivePath))
        val integrity = file.inputStream().use { input ->
            BackupIntegrity.copyAndDigest(input, zip)
        }
        zip.closeEntry()
        return JSONObject()
            .put("path", archivePath)
            .put("sizeBytes", integrity.sizeBytes)
            .put("sha256", integrity.sha256)
            .put("executable", file.canExecute())
    }

    private companion object {
        const val PREFERENCES = "anirudh_storage"
        const val KEY_TREE_URI = "selected_tree_uri"
        const val RESTORE_STAGE_MAX_AGE_MS = 24L * 60L * 60L * 1000L
    }
}
