package com.anirudh.terminal.interfacepack

import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class InterfacePackImporterTest {
    @get:Rule val temporaryFolder = TemporaryFolder()
    private val scene = "glb-scene-test".toByteArray()
    private val sceneHash = MessageDigest.getInstance("SHA-256").digest(scene)
        .joinToString("") { "%02x".format(it) }

    private fun manifest(hash: String = sceneHash) = InterfacePackManifest(
        packId = "studio.midnight",
        version = "1.0.0",
        minimumAppVersionCode = 2,
        sceneFile = "scene/main.glb",
        displayName = "Midnight Studio",
        assetSha256 = mapOf("scene/main.glb" to hash)
    )

    private fun archive(extraPath: String? = null): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write("{}".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("scene/main.glb"))
            zip.write(scene)
            zip.closeEntry()
            if (extraPath != null) {
                zip.putNextEntry(ZipEntry(extraPath))
                zip.write("bad".toByteArray())
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }

    @Test fun importsVerifiedPackIntoAppPrivateDirectory() {
        val root = temporaryFolder.newFolder("packs")
        val result = InterfacePackImporter.import(
            archive().inputStream(), root, 2
        ) { manifest() }
        assertTrue(result.toString(), result is InterfacePackImportResult.Success)
        val pack = (result as InterfacePackImportResult.Success).pack
        assertTrue(File(pack.directory, "scene/main.glb").isFile)
        assertEquals("studio.midnight", pack.packId)
        assertEquals(1, pack.assetCount)
    }

    @Test fun rejectsHashMismatchAndRemovesStagingFiles() {
        val root = temporaryFolder.newFolder("packs")
        val result = InterfacePackImporter.import(
            archive().inputStream(), root, 2
        ) { manifest("0".repeat(64)) }
        assertTrue(result is InterfacePackImportResult.Failure)
        assertFalse(File(root, "studio.midnight/1.0.0").exists())
        assertTrue(root.listFiles().orEmpty().none { it.name.startsWith(".staging-") })
    }

    @Test fun rejectsTraversalAndDoesNotWriteOutsidePackageRoot() {
        val root = temporaryFolder.newFolder("packs")
        val outside = File(root.parentFile, "escape.txt")
        val result = InterfacePackImporter.import(
            archive("../escape.txt").inputStream(), root, 2
        ) { manifest() }
        assertTrue(result is InterfacePackImportResult.Failure)
        assertFalse(outside.exists())
    }

    @Test fun refusesToOverwriteAnInstalledVersion() {
        val root = temporaryFolder.newFolder("packs")
        val first = InterfacePackImporter.import(archive().inputStream(), root, 2) { manifest() }
        val second = InterfacePackImporter.import(archive().inputStream(), root, 2) { manifest() }
        assertTrue(first is InterfacePackImportResult.Success)
        assertTrue(second is InterfacePackImportResult.Failure)
    }
    @Test fun rejectsDuplicateAndCaseCollidingZipPathsBeforeInstallation() {
        val root = temporaryFolder.newFolder("packs")
        val duplicate = InterfacePackImporter.import(
            archive("scene/main.glb").inputStream(), root, 2
        ) { manifest() }
        assertTrue(duplicate is InterfacePackImportResult.Failure)
        assertFalse(File(root, "studio.midnight/1.0.0").exists())
        assertTrue(root.listFiles().orEmpty().none { it.name.startsWith(".staging-") })

        val caseCollision = InterfacePackImporter.import(
            archive("SCENE/main.glb").inputStream(), root, 2
        ) { manifest() }
        assertTrue(caseCollision is InterfacePackImportResult.Failure)
        assertFalse(File(root, "studio.midnight/1.0.0").exists())
    }

    @Test fun rejectsUnreasonablyLongVersionSegments() {
        val root = temporaryFolder.newFolder("packs")
        val invalid = manifest().copy(version = "1234567.1.0")
        val result = InterfacePackImporter.import(
            archive().inputStream(), root, 2
        ) { invalid }
        assertTrue(result is InterfacePackImportResult.Failure)
        assertFalse(File(root, "studio.midnight/1234567.1.0").exists())
    }

}
