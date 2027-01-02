package com.anirudh.terminal

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionPreviewDocumentTest {
    @Test
    fun injectsRestrictiveContentSecurityPolicyIntoExistingHead() {
        val source = "<html><head><title>Demo</title></head><body><canvas></canvas></body></html>"
        val result = MotionPreviewDocument.prepare(source)
        assertTrue(result.contains("Content-Security-Policy"))
        assertTrue(result.contains("connect-src 'none'"))
        assertTrue(result.indexOf("Content-Security-Policy") < result.indexOf("<title>"))
    }

    @Test
    fun wrapsHtmlFragmentsWithOfflinePolicy() {
        val result = MotionPreviewDocument.prepare("<svg><circle cx='10' cy='10' r='5'/></svg>")
        assertTrue(result.startsWith("<!doctype html>"))
        assertTrue(result.contains("<body><svg>"))
        assertTrue(result.contains("frame-src 'none'"))
    }

    @Test
    fun rejectsOversizedSourceBeforePreview() {
        val source = "x".repeat(128 * 1024 + 1)
        assertThrows(IOException::class.java) { MotionPreviewDocument.prepare(source) }
    }
}
