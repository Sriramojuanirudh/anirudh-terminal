package com.anirudh.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TerminalEnvironmentTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun createBuildsPrivateDeveloperDirectoriesAndEnvironment() {
        val root = temporaryFolder.newFolder("app-private-home")
        val workspace = File(root, "projects")
        val cache = File(temporaryFolder.root, "cache")

        val environment = TerminalEnvironment(root, workspace, cache).create().toList()
        val values = environment.associate {
            val separator = it.indexOf('=')
            it.substring(0, separator) to it.substring(separator + 1)
        }

        assertTrue(File(root, "bin").isDirectory)
        assertTrue(File(root, ".local/bin").isDirectory)
        assertTrue(File(root, "usr/bin").isDirectory)
        assertTrue(File(root, "usr/local/bin").isDirectory)
        assertTrue(File(cache, "terminal-tmp").isDirectory)
        assertTrue(workspace.isDirectory)
        assertEquals("/system/bin/sh", values["SHELL"])
        assertEquals(root.absolutePath, values["HOME"])
        assertEquals(workspace.absolutePath, values["PWD"])
        assertEquals(workspace.absolutePath, values["PROJECTS_DIR"])
        assertTrue(values["PATH"].orEmpty().contains(File(root, "bin").absolutePath))
        assertTrue(values["PATH"].orEmpty().endsWith("/system/bin:/system/xbin"))
        assertEquals(File(cache, "terminal-tmp").absolutePath, values["TMPDIR"])
        assertEquals(File(root, ".mkshrc").absolutePath, values["ENV"])
        assertFalse(values["PATH"].orEmpty().contains("/sdcard"))
    }

    @Test
    fun createInstallsUsefulMkshDefaultsAndPersistentHistory() {
        val root = temporaryFolder.newFolder("home")
        TerminalEnvironment(root, File(root, "projects"), File(temporaryFolder.root, "cache")).create()

        val config = File(root, ".mkshrc").readText()
        assertTrue(config.contains("HISTFILE=\"\$HOME/.pdksh_history\""))
        assertTrue(config.contains("HISTSIZE=4096"))
        assertTrue(config.contains("alias ll='ls -l'"))
        assertTrue(config.contains("alias projects='cd \"\$PROJECTS_DIR\"'"))
        assertTrue(config.contains("mkcd()"))
        assertTrue(config.contains("/system/etc/mkshrc"))
    }

    @Test
    fun createNeverOverwritesExistingUserShellConfiguration() {
        val root = temporaryFolder.newFolder("home")
        val userConfig = File(root, ".mkshrc")
        userConfig.writeText("# my custom shell setup\nexport CUSTOM_VALUE=kept\n")

        TerminalEnvironment(root, File(root, "projects"), File(temporaryFolder.root, "cache")).create()

        assertEquals("# my custom shell setup\nexport CUSTOM_VALUE=kept\n", userConfig.readText())
    }

    @Test
    fun createIsRepeatableWithoutChangingUserConfiguration() {
        val root = temporaryFolder.newFolder("home")
        val workspace = File(root, "projects")
        val cache = File(temporaryFolder.root, "cache")
        val first = TerminalEnvironment(root, workspace, cache).create().toList()
        val config = File(root, ".mkshrc").readText()

        val second = TerminalEnvironment(root, workspace, cache).create().toList()

        assertEquals(first, second)
        assertEquals(config, File(root, ".mkshrc").readText())
    }
}
