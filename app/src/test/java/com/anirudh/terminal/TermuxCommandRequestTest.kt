package com.anirudh.terminal

import org.junit.Assert.assertThrows
import org.junit.Test

class TermuxCommandRequestTest {
    @Test fun rejectsShellRelativeOrOutsidePrefixExecutables() {
        assertThrows(IllegalArgumentException::class.java) {
            TermuxCommandRequest("bash", listOf("-c", "echo hi"), "/data/data/com.termux/files/home").validate()
        }
        assertThrows(IllegalArgumentException::class.java) {
            TermuxCommandRequest("/system/bin/sh", emptyList(), "/data/data/com.termux/files/home").validate()
        }
    }

    @Test fun rejectsTraversalAndNulArguments() {
        assertThrows(IllegalArgumentException::class.java) {
            TermuxCommandRequest(
                "/data/data/com.termux/files/usr/bin/python",
                listOf("script.py"),
                "/data/data/com.termux/files/home/../files"
            ).validate()
        }
        assertThrows(IllegalArgumentException::class.java) {
            TermuxCommandRequest(
                "/data/data/com.termux/files/usr/bin/python",
                listOf("bad\u0000arg"),
                "/data/data/com.termux/files/home"
            ).validate()
        }
    }

    @Test fun acceptsExplicitArgumentVectorAndTermuxHomeDirectory() {
        val request = TermuxCommandRequest(
            "/data/data/com.termux/files/usr/bin/python",
            listOf("-m", "pytest"),
            "/data/data/com.termux/files/home/project"
        )
        request.validate()
        val approval = TermuxCommandApproval.approve(request)
        val changed = request.copy(arguments = listOf("-m", "pip", "install", "package"))
        val changedApproval = TermuxCommandApproval.approve(changed)
        org.junit.Assert.assertNotEquals(approval.requestFingerprint, changedApproval.requestFingerprint)
    }
}
