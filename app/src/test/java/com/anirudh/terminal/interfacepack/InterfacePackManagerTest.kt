package com.anirudh.terminal.interfacepack

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class InterfacePackManagerTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    private fun install(root: File, version: String) {
        val directory = File(File(root, "studio.midnight"), version)
        assertTrue(directory.mkdirs())
        File(directory, "manifest.json").writeText("{}")
        File(directory, "scene.glb").writeText("test")
    }

    private val decoder: (ByteArray) -> InterfacePackManifest = {
        InterfacePackManifest("studio.midnight", "1.0.0", 2, "scene.glb", "Midnight")
    }

    @Test fun activatesAndRollsBackBetweenInstalledVersions() {
        val root = temporaryFolder.newFolder("packs")
        install(root, "1.0.0")
        install(root, "2.0.0")
        val manager = InterfacePackManager(root, decoder)

        assertTrue(manager.activate("studio.midnight", "1.0.0"))
        assertTrue(manager.activate("studio.midnight", "2.0.0"))
        assertEquals(ActiveInterfacePack("studio.midnight", "2.0.0"), manager.activePack())
        assertTrue(manager.rollback())
        assertEquals(ActiveInterfacePack("studio.midnight", "1.0.0"), manager.activePack())
    }

    @Test fun refusesActivationOfMissingVersion() {
        val root = temporaryFolder.newFolder("packs")
        val manager = InterfacePackManager(root, decoder)
        assertFalse(manager.activate("studio.midnight", "1.0.0"))
        assertEquals(null, manager.activePack())
    }

    @Test fun listsInstalledVersionsAndMetadata() {
        val root = temporaryFolder.newFolder("packs")
        install(root, "1.0.0")
        val manager = InterfacePackManager(root, decoder)
        val packs = manager.installedPacks()
        assertEquals(1, packs.size)
        assertEquals("Midnight", packs.first().displayName)
        assertEquals("scene.glb", packs.first().sceneFile)
    }
}
