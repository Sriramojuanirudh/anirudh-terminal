package com.anirudh.terminal

import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Builds a predictable, app-private environment for Android's interactive mksh.
 * Existing user shell configuration is never overwritten during app upgrades.
 */
internal class TerminalEnvironment(
    private val homeDirectory: File,
    private val workspaceDirectory: File,
    private val cacheDirectory: File
) {
    fun create(): Array<String> {
        val home = ensureDirectory(homeDirectory)
        val workspace = ensureDirectory(workspaceDirectory)
        val cache = ensureDirectory(cacheDirectory)

        val binDirectories = listOf(
            File(home, "bin"),
            File(home, ".local/bin"),
            File(home, "usr/bin"),
            File(home, "usr/local/bin")
        )
        binDirectories.forEach(::ensureDirectory)

        val config = ensureDirectory(File(home, ".config"))
        val data = ensureDirectory(File(home, ".local/share"))
        val temporary = ensureDirectory(File(cache, "terminal-tmp"))
        val shellRc = File(home, ".mkshrc")
        ensureDefaultShellConfig(shellRc)

        val path = (binDirectories.map { it.absolutePath } +
            listOf("/system/bin", "/system/xbin")).joinToString(File.pathSeparator)

        return arrayOf(
            "TERM=xterm-256color",
            "COLORTERM=truecolor",
            "SHELL=/system/bin/sh",
            "HOME=${home.absolutePath}",
            "PWD=${workspace.absolutePath}",
            "PATH=$path",
            "TMPDIR=${temporary.absolutePath}",
            "XDG_CONFIG_HOME=${config.absolutePath}",
            "XDG_CACHE_HOME=${cache.absolutePath}",
            "XDG_DATA_HOME=${data.absolutePath}",
            "PROJECTS_DIR=${workspace.absolutePath}",
            "ENV=${shellRc.absolutePath}",
            "ANDROID_ROOT=/system",
            "ANDROID_DATA=/data",
            "ANDROID_STORAGE=/storage"
        )
    }

    private fun ensureDirectory(directory: File): File {
        if (!directory.exists() && !directory.mkdirs() && !directory.isDirectory) {
            throw IOException("Unable to create terminal directory: ${directory.name}")
        }
        if (!directory.isDirectory) {
            throw IOException("Terminal path is not a directory: ${directory.name}")
        }
        return directory
    }

    private fun ensureDefaultShellConfig(target: File) {
        if (target.exists()) {
            if (!target.isFile) throw IOException("Shell configuration path is not a file.")
            return
        }

        val parent = target.parentFile ?: throw IOException("Shell configuration has no parent.")
        val temporary = Files.createTempFile(parent.toPath(), ".mkshrc-", ".tmp")
        try {
            Files.write(temporary, DEFAULT_MKSHRC.toByteArray(Charsets.UTF_8))
            try {
                Files.move(temporary, target.toPath(), StandardCopyOption.ATOMIC_MOVE)
            } catch (_: AtomicMoveNotSupportedException) {
                try {
                    Files.move(temporary, target.toPath())
                } catch (_: java.nio.file.FileAlreadyExistsException) {
                    // Another process created the user's file first. Preserve it.
                }
            } catch (_: java.nio.file.FileAlreadyExistsException) {
                // Another process created the user's file first. Preserve it.
            }
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    private companion object {
        val DEFAULT_MKSHRC = """
            # ANIRUDH TERMINAL user shell configuration.
            # Keep this file editable. App upgrades do not replace it.
            if [ -r /system/etc/mkshrc ]; then
                . /system/etc/mkshrc
            fi

            export HISTFILE="${'
            HISTSIZE=4096
            PS1='anirudh$ '

            alias ll='ls -l'
            alias la='ls -A'
            alias l='ls -CF'
            alias ..='cd ..'
            alias ...='cd ../..'
            alias c='clear'
            alias projects='cd "${'

            mkcd() {
                [ -n "$1" ] || return 2
                mkdir -p "$1" && cd "$1"
            }
        """.trimIndent() + "\n"
    }
}
}HOME/.pdksh_history"
            HISTSIZE=4096
            PS1='anirudh$ '

            alias ll='ls -l'
            alias la='ls -A'
            alias l='ls -CF'
            alias ..='cd ..'
            alias ...='cd ../..'
            alias c='clear'
            alias projects='cd "$PROJECTS_DIR"'

            mkcd() {
                [ -n "$1" ] || return 2
                mkdir -p "$1" && cd "$1"
            }
        """.trimIndent() + "\n"
    }
}
}PROJECTS_DIR"'

            mkcd() {
                [ -n "$1" ] || return 2
                mkdir -p "$1" && cd "$1"
            }
        """.trimIndent() + "\n"
    }
}
}HOME/.pdksh_history"
            HISTSIZE=4096
            PS1='anirudh$ '

            alias ll='ls -l'
            alias la='ls -A'
            alias l='ls -CF'
            alias ..='cd ..'
            alias ...='cd ../..'
            alias c='clear'
            alias projects='cd "$PROJECTS_DIR"'

            mkcd() {
                [ -n "$1" ] || return 2
                mkdir -p "$1" && cd "$1"
            }
        """.trimIndent() + "\n"
    }
}
