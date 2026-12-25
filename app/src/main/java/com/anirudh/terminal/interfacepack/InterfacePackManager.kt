package com.anirudh.terminal.interfacepack

import java.io.File

data class ActiveInterfacePack(val packId: String, val version: String)

/** Local package catalogue and active-version pointer. All package data stays app-private. */
class InterfacePackManager(
    private val packsRoot: File,
    private val decodeManifest: (ByteArray) -> InterfacePackManifest
) {
    private val activeFile = File(packsRoot, "active-pack")
    private val previousFile = File(packsRoot, "previous-pack")

    fun installedPacks(): List<InstalledInterfacePack> {
        if (!packsRoot.isDirectory) return emptyList()
        return packsRoot.listFiles().orEmpty()
            .filter { it.isDirectory && !it.name.startsWith(".") }
            .flatMap { packDir ->
                packDir.listFiles().orEmpty()
                    .filter { it.isDirectory && File(it, "manifest.json").isFile }
                    .map { versionDir ->
                        InstalledInterfacePack(
                            packId = packDir.name,
                            version = versionDir.name,
                            displayName = runCatching { decodeManifest(File(versionDir, "manifest.json").readBytes()).displayName }.getOrDefault(versionDir.name),
                            sceneFile = runCatching { decodeManifest(File(versionDir, "manifest.json").readBytes()).sceneFile }.getOrDefault(""),
                            directory = versionDir,
                            assetCount = versionDir.walkTopDown().count { it.isFile } - 1,
                            totalBytes = versionDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                        )
                    }
            }
            .sortedWith(compareBy({ it.packId }, { it.version }))
    }

    fun activePack(): ActiveInterfacePack? = readPointer(activeFile)

    fun activate(packId: String, version: String): Boolean {
        if (!isSafeSegment(packId) || !isSafeSegment(version)) return false
        val target = File(File(packsRoot, packId), version)
        if (!target.isDirectory || !File(target, "manifest.json").isFile) return false
        val current = readPointer(activeFile)
        if (current?.packId == packId && current.version == version) return true
        if (current != null && !writePointer(previousFile, current)) return false
        return writePointer(activeFile, ActiveInterfacePack(packId, version))
    }

    /** Restores the immediately previous active package version, if it is still installed. */
    fun rollback(): Boolean {
        val previous = readPointer(previousFile) ?: return false
        val target = File(File(packsRoot, previous.packId), previous.version)
        if (!target.isDirectory || !File(target, "manifest.json").isFile) return false
        val current = readPointer(activeFile)
        if (current != null && !writePointer(previousFile, current)) return false
        return writePointer(activeFile, previous)
    }

    private fun isSafeSegment(value: String): Boolean =
        value.matches(Regex("[a-z0-9][a-z0-9._-]{2,63}")) &&
            !value.contains("..")

    private fun readPointer(file: File): ActiveInterfacePack? {
        if (!file.isFile) return null
        val parts = file.readText(Charsets.UTF_8).trim().split('\n')
        if (parts.size != 2 || !isSafeSegment(parts[0]) || !isSafeSegment(parts[1])) return null
        return ActiveInterfacePack(parts[0], parts[1])
    }

    private fun writePointer(file: File, pointer: ActiveInterfacePack): Boolean {
        if (!isSafeSegment(pointer.packId) || !isSafeSegment(pointer.version)) return false
        if (!packsRoot.exists() && !packsRoot.mkdirs()) return false
        val temporary = File(packsRoot, file.name + ".tmp")
        return try {
            temporary.writeText(pointer.packId + "\n" + pointer.version, Charsets.UTF_8)
            java.nio.file.Files.move(
                temporary.toPath(),
                file.toPath(),
                java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                java.nio.file.StandardCopyOption.REPLACE_EXISTING
            )
            true
        } catch (_: Exception) {
            temporary.delete()
            false
        }
    }
}
