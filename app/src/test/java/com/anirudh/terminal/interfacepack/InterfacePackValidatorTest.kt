package com.anirudh.terminal.interfacepack

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterfacePackValidatorTest {
    private val manifest = InterfacePackManifest(
        packId = "studio.midnight",
        version = "1.0.0",
        minimumAppVersionCode = 2,
        sceneFile = "scene/main.glb",
        displayName = "Midnight Studio"
    )
    private val validEntries = listOf(
        InterfacePackEntry("manifest.json", 512),
        InterfacePackEntry("scene/main.glb", 2_000_000),
        InterfacePackEntry("textures/albedo.webp", 300_000)
    )

    @Test fun acceptsBoundedAssetOnlyPack() {
        val result = InterfacePackValidator.validate(manifest, validEntries, 2)
        assertTrue(result.errors.toString(), result.valid)
        assertEquals(3, result.assetCount)
        assertEquals(2_300_512L, result.totalUncompressedBytes)
    }

    @Test fun rejectsZipSlipAndAbsolutePaths() {
        val result = InterfacePackValidator.validate(
            manifest, validEntries + InterfacePackEntry("../outside/file.png", 10), 2
        )
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains("Unsafe archive path") })
    }

    @Test fun rejectsExecutableAndUnknownAssetTypes() {
        val result = InterfacePackValidator.validate(
            manifest, validEntries + InterfacePackEntry("scripts/install.sh", 10), 2
        )
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains("Unsupported asset type") })
    }

    @Test fun rejectsDuplicatePathsIgnoringCase() {
        val result = InterfacePackValidator.validate(
            manifest, validEntries + InterfacePackEntry("SCENE/MAIN.GLB", 10), 2
        )
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains("Duplicate archive path") })
    }

    @Test fun rejectsOversizedFilesAndUnsupportedAppVersion() {
        val oversized = validEntries + InterfacePackEntry("textures/huge.ktx2", 151L * 1024L * 1024L)
        val result = InterfacePackValidator.validate(manifest.copy(minimumAppVersionCode = 3), oversized, 2)
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains("per-file size limit") })
        assertTrue(result.errors.any { it.contains("newer") })
    }

    @Test fun rejectsTraversalInDirectoryEntriesToo() {
        val result = InterfacePackValidator.validate(
            manifest, validEntries + InterfacePackEntry("../escape/", 0, isDirectory = true), 2
        )
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains("Unsafe archive path") })
    }

    @Test fun rejectsPackagesOverAggregateSizeLimit() {
        val result = InterfacePackValidator.validate(
            manifest,
            listOf(
                InterfacePackEntry("manifest.json", 1),
                InterfacePackEntry("scene/main.glb", 149L * 1024L * 1024L),
                InterfacePackEntry("textures/a.ktx2", 149L * 1024L * 1024L),
                InterfacePackEntry("textures/b.ktx2", 149L * 1024L * 1024L),
                InterfacePackEntry("textures/c.ktx2", 60L * 1024L * 1024L)
            ),
            2
        )
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains("500 MiB") })
    }

    @Test fun rejectsMissingManifestAndInvalidScene() {
        val result = InterfacePackValidator.validate(
            manifest.copy(sceneFile = "../main.gltf"),
            listOf(InterfacePackEntry("scene/main.glb", 100)), 2
        )
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains("manifest.json") })
        assertTrue(result.errors.any { it.contains("scene file") })
    }
}
